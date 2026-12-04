package com.papercliff.app.engine

import android.app.KeyguardManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.ViewConfiguration
import androidx.core.content.ContextCompat
import com.papercliff.app.R
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.data.Settings
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.Transition
import com.papercliff.app.engine.EngineAction.Advance
import com.papercliff.app.engine.EngineAction.BatteryPaused
import com.papercliff.app.engine.EngineAction.CancelTick
import com.papercliff.app.engine.EngineAction.NotifyColors
import com.papercliff.app.engine.EngineAction.ResetClock
import com.papercliff.app.engine.EngineAction.ScheduleTick
import com.papercliff.app.engine.EngineAction.WriteStaticLock
import com.papercliff.app.engine.EngineEvent.Battery
import com.papercliff.app.engine.EngineEvent.DoubleTap
import com.papercliff.app.engine.EngineEvent.PowerConnected
import com.papercliff.app.engine.EngineEvent.ScreenOff
import com.papercliff.app.engine.EngineEvent.ScreenOn
import com.papercliff.app.engine.EngineEvent.Skip
import com.papercliff.app.engine.EngineEvent.Tick
import com.papercliff.app.engine.EngineEvent.UserPresent
import com.papercliff.app.engine.EngineEvent.Visible
import com.papercliff.app.graph
import com.papercliff.app.notify.Alerts
import com.papercliff.app.notify.WallpaperCheckWorker
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.SrcRect
import com.papercliff.app.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * El fondo animado. Corre en el proceso de la app y comparte con ella los datos y el [EngineHub].
 *
 * Los sucesos del sistema llegan a un receptor del servicio, no de cada motor, para no recibirlos dos veces cuando hay
 * vista previa, y se reparten a los motores que no son vista previa. Los de vista previa dibujan pero no cambian nada.
 */
class PaperCliffWallpaperService : WallpaperService() {
    private val app by lazy { graph() }
    private val engines = mutableListOf<PaperCliffEngine>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val e = when (intent.action) {
                Intent.ACTION_SCREEN_ON -> ScreenOn
                Intent.ACTION_SCREEN_OFF -> ScreenOff
                Intent.ACTION_USER_PRESENT -> UserPresent
                Intent.ACTION_POWER_CONNECTED -> PowerConnected
                else -> return
            }
            engines.filterNot { it.isPreview }.forEach { it.onBroadcast(e) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_POWER_CONNECTED)
        }
        // EXPORTED a propósito: USER_PRESENT lo envía SystemUI, y con NOT_EXPORTED no llega (Fase 0).
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        super.onDestroy()
    }

    override fun onCreateEngine(): Engine = PaperCliffEngine()

    /** El último ACTION_BATTERY_CHANGED: es una difusión fija, se lee sin quedarse escuchando. */
    private fun battery(): Battery? {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return Battery(level * 100 / scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
    }

    inner class PaperCliffEngine : Engine(), EngineListener {
        private val scope = MainScope()
        private val jobs = Mutex()
        private val handler = Handler(Looper.getMainLooper())
        private val clock = SystemClockSource
        private val controller = EngineController(clock)
        private val frames = FrameSource(app.carousels, app.edits, BitmapLoader(this@PaperCliffWallpaperService), BlurCache())
        private val render = RenderLoop()
        private val lockWriter = StaticLockWriter(this@PaperCliffWallpaperService)
        private val keyguard = getSystemService(KeyguardManager::class.java)
        private val tap = DoubleTapDetector(ViewConfiguration.get(this@PaperCliffWallpaperService).scaledDoubleTapSlop.toFloat())
        private val tick = Runnable { send(Tick) }

        /** Sin fotos: el fondo liso `bg` del prototipo (el color de la ventana de la app), como un bitmap de 1×1. */
        private val bgFrame by lazy {
            val bg = Bitmap.createBitmap(intArrayOf(getColor(R.color.window_background)), 1, 1, Bitmap.Config.ARGB_8888)
            RenderFrame(bg, SrcRect(0f, 0f, 1f, 1f), emptyList(), 0f)
        }

        private var settings = Settings()
        private var config: EngineConfig? = null
        private var homeBlur = false
        private var locked = false // el bloqueo está delante: decide qué carrusel dibuja un motor que está en las dos
        private var lastBattery: Battery? = null
        private var batteryPaused = false // cada motor empieza sin pausa, igual que su controlador
        private val problems = ScreenProblems() // NO_ITEMS por pantalla: el del bloqueo con foto fija, writeStaticLock y staticLock
        private var uncounted = emptySet<Long>() // carruseles que loadConfig no pudo contar (sin permiso): su 0 no es «sin fotos»
        private var widgetDirty = false // el widget se refresca al terminar el bloque, con el estado ya publicado
        private var shownKey: List<Any?>? = null
        private var shownFrame: RenderFrame? = null
        private var goingAwayAt = -GOING_AWAY_MS
        private var lastUpAt = -SAME_TAP_MS

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(!isPreview)
            engines += this
            serial {
                config = loadConfig()
                refresh(animate = false) // ya hay superficie: la foto está antes del primer suceso (y de sus colores)
            }
            if (!isPreview) {
                app.engineHub.attach(this)
                // Al poner el fondo, el sistema pide los colores antes de que haya foto (null): que se avisen en el
                // primer apagado. La foto fija ya empieza desactualizada, así que no añade escrituras.
                controller.contentChanged()
                // El controlador no sabe si la pantalla está encendida hasta el primer ScreenOn o ScreenOff.
                send(if (getSystemService(PowerManager::class.java).isInteractive) ScreenOn else ScreenOff)
                updateWidget() // vuelve a ser el fondo: el widget deja el «Activa Paper Cliff»
            }
        }

        override fun onDestroy() {
            engines -= this
            if (!isPreview) {
                app.engineHub.detach(this)
                if (engines.none { !it.isPreview }) {
                    app.engineHub.publish(app.engineHub.status.value.copy(active = false))
                    WidgetUpdater.updateAll(this@PaperCliffWallpaperService) // sin motor, el widget deja de contar
                    guarded("No se pudo encolar la comprobación del fondo") { WallpaperCheckWorker.schedule(this@PaperCliffWallpaperService) }
                }
            }
            handler.removeCallbacks(tick)
            scope.cancel()
            render.release()
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            render.surfaceChanged(holder, width, height)
            // Al girar o en un plegable cambia la proporción: se recarga al tamaño nuevo.
            serial { refresh(animate = false) }
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            render.draw()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            render.surfaceDestroyed()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            val kg = keyguard.isKeyguardLocked
            Log.i(TAG, "motor visible=$visible bloqueo=$kg")
            serial {
                locked = kg
                if (visible) config = config?.copy(lockMode = lockMode())
                if (!isPreview) process(Visible(visible, kg))
                if (visible) refresh(animate = false)
            }
        }

        override fun onWallpaperFlagsChanged(which: Int) = serial {
            config = config?.copy(lockMode = lockMode())
            refresh(animate = false)
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (!isPreview) touch(event.actionMasked, event.x, event.y, event.eventTime)
        }

        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: Bundle?, resultRequested: Boolean): Bundle? {
            if (!isPreview) when (action) {
                // Llega ≈1 s antes que USER_PRESENT: así el cambio coincide con la animación de desbloqueo.
                KEYGUARD_GOING_AWAY -> {
                    goingAwayAt = SystemClock.uptimeMillis()
                    send(UserPresent)
                }
                WallpaperManager.COMMAND_TAP -> {
                    val t = SystemClock.uptimeMillis()
                    if (t - lastUpAt >= SAME_TAP_MS) {
                        touch(MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat(), t)
                        touch(MotionEvent.ACTION_UP, x.toFloat(), y.toFloat(), t)
                    }
                }
            }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        override fun onComputeColors(): WallpaperColors? {
            val f = shownFrame ?: return null
            val h = (COLORS_PX * render.height / render.width.coerceAtLeast(1)).coerceAtLeast(1)
            return render.snapshot(f, COLORS_PX, h)?.let(WallpaperColors::fromBitmap)
        }

        override fun onSkip(screens: Set<Screen>) = send(Skip(screens))

        override fun onReload() = serial {
            controller.contentChanged() // la edición o la foto pudo cambiar sin un Advance
            config = loadConfig()
            updateWidget()
            refresh(animate = false) // otra edición da otro fotograma (bitmap, filtro o atenuado): se ve al momento
            process(Tick) // «evaluar ahora» con los datos nuevos
            staticLock()
            preload()
        }

        /** Un suceso del receptor del servicio. */
        fun onBroadcast(e: EngineEvent) {
            // El USER_PRESENT real llega ≈1 s después de keyguardgoingaway, que ya contó como desbloqueo.
            if (e == UserPresent && SystemClock.uptimeMillis() - goingAwayAt < GOING_AWAY_MS) return
            send(e)
        }

        /** Alimenta el detector de doble toque. Un toque que llega por onTouchEvent y por el comando tap cuenta una vez. */
        private fun touch(action: Int, x: Float, y: Float, t: Long) {
            if (action == MotionEvent.ACTION_UP) {
                if (t - lastUpAt < SAME_TAP_MS) return
                lastUpAt = t
            }
            if (tap.onTouch(action, x, y, t)) send(DoubleTap)
        }

        private fun send(e: EngineEvent) = serial {
            when (e) {
                ScreenOn, ScreenOff -> locked = keyguard.isKeyguardLocked
                UserPresent -> locked = false
                else -> Unit
            }
            process(e)
            // En Tick el cambio puede quedar pendiente; al encender o desbloquear, la cuenta del widget puede llevar rato quieta.
            if (e == Tick || e == ScreenOn || e == UserPresent) updateWidget()
            guarded("No se pudo anotar el uso de CPU") { app.usage.sample() }
            when (e) {
                ScreenOff -> {
                    refresh(animate = false)
                    staticLock()
                    preload()
                }
                // Si el motor está en las dos pantallas, al desbloquear pasa del bloqueo al inicio con su transición.
                UserPresent -> refresh(animate = true, config?.home?.rhythm?.transition ?: Transition.FADE)
                else -> Unit
            }
        }

        /**
         * Todo el trabajo del motor va de uno en uno, en el hilo principal: los sucesos se aplican en orden y cada
         * acción espera a la anterior (la foto fija y los colores, al cambio que los precede).
         */
        private fun serial(block: suspend () -> Unit) {
            scope.launch {
                jobs.withLock {
                    guarded("Fallo en el motor") { block() }
                    publish()
                    flushWidget()
                }
            }
        }

        /**
         * Ejecuta [block] y, si falla, lo anota y sigue (sin permiso → `NO_PERMISSION`). Un fallo de la base de datos o
         * de una foto dañada no puede tumbar el proceso, que es el de la app, ni dejar sin hacer lo que viene detrás.
         */
        private inline fun guarded(what: String, block: () -> Unit) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                noPermission()
                Log.w(TAG, "Sin permiso de fotos", e)
            } catch (e: Exception) {
                Log.w(TAG, what, e)
            }
        }

        /** Pasa [e] al controlador (antes la batería, si cambió) y ejecuta sus acciones en el orden recibido. */
        private suspend fun process(e: EngineEvent) {
            val b = battery()
            if (b != null && b != lastBattery) {
                lastBattery = b
                run(controller.handle(b, config ?: return))
            }
            run(controller.handle(e, config ?: return))
        }

        /** Cada acción por separado: el controlador ya las dio por hechas, y el temporizador se programa siempre. */
        private suspend fun run(actions: List<EngineAction>) {
            for (a in actions) guarded("No se pudo ejecutar $a") {
                when (a) {
                    is Advance -> advance(a)
                    is ResetClock -> {
                        app.carousels.resetClock(a.carouselIds)
                        config = loadConfig()
                    }
                    is BatteryPaused -> {
                        // Solo al entrar en la pausa; el id fijo evita que dos motores apilen el aviso.
                        if (a.paused && !batteryPaused && !isPreview) Alerts.batteryPaused(this@PaperCliffWallpaperService, config?.lowBatteryThreshold ?: 0)
                        batteryPaused = a.paused
                    }
                    WriteStaticLock -> writeStaticLock()
                    NotifyColors -> notifyColorsChanged()
                    // En tiempo de reloj, y Handler cuenta en uptimeMillis: se programa la espera que falta.
                    is ScheduleTick -> {
                        handler.removeCallbacks(tick)
                        handler.postDelayed(tick, maxOf(0L, a.atMillis - clock.now()))
                    }
                    CancelTick -> handler.removeCallbacks(tick)
                }
            }
        }

        private suspend fun advance(a: Advance) {
            for (id in a.carouselIds) {
                Log.i(TAG, "cambio carrusel=$id item=${app.carousels.advance(id)?.value} animado=${a.animate}")
            }
            guarded("No se pudo anotar el cambio") { app.usage.onChange() }
            config = loadConfig() // sin contentChanged(): este cambio ya lo cuenta el controlador
            // Sin animar (R3 al encender, o con la pantalla apagada), con Corte en cuanto carga: antes de que se vea.
            refresh(a.animate, if (a.animate) a.transition else Transition.CUT)
            updateWidget()
            preload()
        }

        /** El widget decodifica en otro hilo; aquí solo se lanza. */
        private fun updateWidget() {
            widgetDirty = !isPreview
        }

        /** Tras `publish()`: el widget lee el estado del motor del hub, que hasta entonces es el del suceso anterior. */
        private fun flushWidget() {
            if (!widgetDirty) return
            widgetDirty = false
            guarded("No se pudo actualizar el widget") { WidgetUpdater.updateAll(this@PaperCliffWallpaperService) }
        }

        private suspend fun writeStaticLock() {
            val w = render.width
            val h = render.height
            if (w == 0) return
            val f = frames.current(Screen.LOCK, w, h, homeBlur = false).also { loaded(Screen.LOCK, it) } ?: return
            val b = render.snapshot(f.frame, w, h) ?: return
            Log.i(TAG, "planB escrito=${withContext(Dispatchers.IO) { lockWriter.write(b) }}")
        }

        /**
         * Muestra el fondo actual de la pantalla que dibuja este motor si lo que se dibuja cambió: mostrar lo mismo
         * otra vez cortaría una transición en marcha. Sin fotos o sin permiso, el fondo liso: nunca negro. Si la foto
         * no se puede cargar (dañada, sin memoria), no hay nada nuevo: se queda lo que se ve.
         */
        private suspend fun refresh(animate: Boolean, transition: Transition = Transition.CUT) {
            val w = render.width
            val h = render.height
            if (w == 0) return
            val screen = drawnScreen()
            val f = try {
                frames.current(screen, w, h, screen == Screen.HOME && homeBlur).also { loaded(screen, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.w(TAG, "Sin permiso de fotos", e)
                noPermission()
                null
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo cargar la foto", e)
                if (shownFrame != null) return
                null // aún no hay nada: el fondo liso
            }
            val frame = f?.frame ?: bgFrame
            // Lo que se dibuja, no la pantalla: bloqueo e inicio con el mismo carrusel dan el mismo fotograma.
            val key = listOf(frame.bitmap, frame.src, frame.steps.map { it.toList() }, frame.dim)
            if (key == shownKey) return
            if (render.show(frame, transition, animate)) {
                shownKey = key
                shownFrame = frame
            }
        }

        /** El plan de [screen]: solo si tiene carrusel. */
        private fun plan(screen: Screen): ScreenPlan? = if (screen == Screen.LOCK) config?.lock else config?.home

        /** Anota el problema de [screen] tras cargar su foto ([f]) y avisa al entrar en NO_ITEMS, con el nombre del carrusel. */
        private suspend fun loaded(screen: Screen, f: LoadedFrame?) {
            val id = plan(screen)?.carouselId
            if (problems.loaded(screen, hasCarousel = id != null, hasPhoto = f != null)) noItems(id)
        }

        /** Plan B: con 0 fotos nada carga ni escribe el bloqueo, así que su NO_ITEMS sale del plan (al apagar y al recargar). */
        private suspend fun staticLock() {
            val c = config ?: return
            if (problems.staticLock(c, counted = c.lock == null || c.lock.carouselId !in uncounted)) noItems(c.lock?.carouselId)
        }

        /** Aviso de NO_ITEMS con el nombre del carrusel [id]; nunca desde la vista previa. */
        private suspend fun noItems(id: Long?) {
            if (isPreview || id == null) return
            val name = app.carousels.get(id)?.name ?: return
            Alerts.noItems(this@PaperCliffWallpaperService, name)
        }

        /** Sin permiso de fotos. Al entrar en el estado avisa, solo un motor real (el id fijo evita duplicados). */
        private fun noPermission() {
            if (problems.noPermission() && !isPreview) Alerts.noPermission(this@PaperCliffWallpaperService)
        }

        /** Deja preparada la siguiente foto de cada pantalla. Es opcional: si falla, se cargará al mostrarla. */
        private suspend fun preload() {
            if (render.width == 0) return
            for (s in Screen.entries) {
                guarded("No se pudo preparar la siguiente foto") { frames.preloadNext(s, render.width, render.height) }
            }
        }

        /** Qué carrusel dibuja este motor. Con STATIC, el del inicio: el bloqueo lo lleva el plan B. */
        private fun drawnScreen(): Screen {
            val flags = if (Build.VERSION.SDK_INT >= 34) wallpaperFlags else 0
            return when {
                config?.lockMode == LockMode.STATIC -> Screen.HOME
                flags == WallpaperManager.FLAG_LOCK -> Screen.LOCK
                flags == WallpaperManager.FLAG_SYSTEM -> Screen.HOME
                locked -> Screen.LOCK
                else -> Screen.HOME
            }
        }

        private fun lockMode(): LockMode = LockPlacement.resolve(
            settings.lockScreenMode,
            Build.VERSION.SDK_INT,
            if (Build.VERSION.SDK_INT >= 34) wallpaperFlags else null,
            WallpaperManager.getInstance(this@PaperCliffWallpaperService).getWallpaperId(WallpaperManager.FLAG_LOCK),
        )

        private suspend fun loadConfig(): EngineConfig {
            val repo = app.carousels
            settings = app.settings.settings.first()
            val assigned = repo.observeAssignments().first()
            val rotations = repo.observeRotations().first()
            suspend fun carousel(s: Screen): Carousel? =
                (assigned[s] as? ScreenAssignment.CarouselRef)?.let { repo.get(it.carouselId) }
            val unread = mutableSetOf<Long>()
            suspend fun plan(c: Carousel?): ScreenPlan? = c?.let {
                // Sin permiso, 0 fotos: no avanza. NO_PERMISSION lo publica la carga de la foto, que lanza lo mismo.
                val count = try { repo.resolvedItems(it).size } catch (e: SecurityException) { unread += it.id; 0 }
                ScreenPlan(it.id, it.rhythm, rotations[it.id]?.lastChangeAt ?: clock.now(), count)
            }
            val home = carousel(Screen.HOME)
            homeBlur = home?.blurOnHome == true
            val s = settings
            return EngineConfig(
                plan(carousel(Screen.LOCK)), plan(home), s.paused, s.masterDoubleTap, s.masterScreenOffOnly,
                s.lowBatteryPause, s.lowBatteryThreshold, lockMode(),
            ).also { uncounted = unread }
        }

        private fun publish() {
            if (isPreview) return
            val c = config
            // pending son ids de carrusel: cada uno pasa a su pantalla, o a las dos si se comparte.
            val pending = controller.pending.flatMap { id ->
                listOfNotNull(Screen.LOCK.takeIf { c?.lock?.carouselId == id }, Screen.HOME.takeIf { c?.home?.carouselId == id })
            }.toSet()
            app.engineHub.publish(
                EngineStatus(true, settings.paused, batteryPaused, pending, c?.lockMode ?: LockMode.ANIMATED, problems.snapshot()),
            )
        }
    }

    private companion object {
        const val TAG = "PaperCliff"
        const val KEYGUARD_GOING_AWAY = "android.wallpaper.keyguardgoingaway"
        /** El USER_PRESENT que llega en este margen tras keyguardgoingaway es el mismo desbloqueo. */
        const val GOING_AWAY_MS = 3_000L
        /** Un toque que llega por onTouchEvent y por el comando tap con menos de esto de diferencia es el mismo. */
        const val SAME_TAP_MS = 50L
        /** Lado de la imagen de la que se sacan los colores del sistema. */
        const val COLORS_PX = 64
    }
}
