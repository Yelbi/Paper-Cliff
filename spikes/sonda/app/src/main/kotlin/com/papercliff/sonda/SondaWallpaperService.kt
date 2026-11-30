package com.papercliff.sonda

import android.Manifest
import android.app.KeyguardManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.TypedValue
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.hypot

/**
 * Fondo animado de diagnóstico. Registra todo lo que le pasa (SondaLog) y lo pinta en pantalla.
 * Los sucesos del sistema y los experimentos globales (plan B, ubicación, contadores) viven en el
 * servicio, para que haya una sola línea por suceso aunque existan varios motores.
 */
class SondaWallpaperService : WallpaperService() {

    private val engines = mutableListOf<SondaEngine>()
    private val nextId = AtomicInteger(0)
    private val totalFrames = AtomicInteger(0)
    private val totalChanges = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var ioThread: HandlerThread
    private lateinit var ioHandler: Handler
    private var planBCount = 0
    private var lastLocationAt = 0L

    private fun log(line: String) = SondaLog.write(this, line)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val name = when (i.action) {
                Intent.ACTION_SCREEN_ON -> "SCREEN_ON"
                Intent.ACTION_SCREEN_OFF -> "SCREEN_OFF"
                Intent.ACTION_USER_PRESENT -> "USER_PRESENT"
                Intent.ACTION_POWER_CONNECTED -> "POWER_CONNECTED"
                Intent.ACTION_POWER_DISCONNECTED -> "POWER_DISCONNECTED"
                else -> return
            }
            log("EVENTO $name")
            val real = engines.filter { !it.isPreview }
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    ioHandler.post { planB() }
                    real.forEach { it.onScreenOff() }
                }
                Intent.ACTION_USER_PRESENT -> real.forEach { it.change("DESBLOQUEO") }
            }
        }
    }

    private val counters = object : Runnable {
        override fun run() {
            val bat = getSystemService(BatteryManager::class.java)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            log("CONTADORES cpuMs=${Process.getElapsedCpuTime()} cuadros=${totalFrames.get()} cambios=${totalChanges.get()} bateria=$bat")
            mainHandler.postDelayed(this, COUNTERS_EVERY_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ioThread = HandlerThread("sonda-io").also { it.start() }
        ioHandler = Handler(ioThread.looper)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            // EXPORTED a propósito: USER_PRESENT lo envía SystemUI (uid de app), y un receptor
            // NOT_EXPORTED no lo recibe. Visto en el emulador con Android 16 el 30/11/2026.
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        mainHandler.post(counters)
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        mainHandler.removeCallbacks(counters)
        ioThread.quitSafely()
        super.onDestroy()
    }

    override fun onCreateEngine(): Engine = SondaEngine(nextId.getAndIncrement())

    /** Plan B: con el fondo animado en el inicio, poner una foto fija en el bloqueo al apagar la pantalla. */
    private fun planB() {
        if (!SondaPrefs.planB(this)) return
        val n = ++planBCount
        try {
            val dm = resources.displayMetrics
            val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(PLAN_B_COLOR)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 48f, dm)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("PLAN B #$n", dm.widthPixels / 2f, dm.heightPixels * 0.6f, p)
            WallpaperManager.getInstance(this).setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
            log("PLAN_B setBitmap n=$n ok")
        } catch (t: Throwable) {
            log("PLAN_B error ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    /** Ubicación con el fondo visible, como mucho una vez cada 10 minutos. */
    private fun maybeLocation() {
        val now = SystemClock.elapsedRealtime()
        if (lastLocationAt != 0L && now - lastLocationAt < LOCATION_EVERY_MS) return
        lastLocationAt = now
        val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            log("UBICACION sin permiso")
            return
        }
        try {
            val lm = getSystemService(LocationManager::class.java)
            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                fine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> LocationManager.NETWORK_PROVIDER
            }
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, mainExecutor) { loc -> logLocation(loc, provider) }
            } else {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, object : LocationListener {
                    override fun onLocationChanged(location: Location) = logLocation(location, provider)
                }, Looper.getMainLooper())
            }
        } catch (t: Throwable) {
            log("UBICACION error ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    private fun logLocation(loc: Location?, provider: String) {
        if (loc == null) {
            log("UBICACION nula")
        } else {
            val lat = String.format(Locale.US, "%.2f", loc.latitude)
            val lon = String.format(Locale.US, "%.2f", loc.longitude)
            log("UBICACION ok lat=$lat lon=$lon precision=${loc.accuracy.toInt()} proveedor=$provider")
        }
    }

    inner class SondaEngine(private val id: Int) : Engine() {
        private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
        private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)
        private var locked = false
        private var touches = 0
        private var doubles = 0
        private var changes = 0
        private var altTone = false
        private var fadeStart = 0L
        private var fadeFrom = 0
        private var lastUpTime = 0L
        private var lastUpX = 0f
        private var lastUpY = 0f
        private var colorsPending = false
        private var width = 0
        private var height = 0

        private fun tag() = "MOTOR #$id"

        private val frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                draw()
                if (fadeStart != 0L && SystemClock.uptimeMillis() - fadeStart < FADE_MS) {
                    Choreographer.getInstance().postFrameCallback(this)
                } else {
                    fadeStart = 0L
                    draw()
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            engines += this
            log("${tag()} crear preview=$isPreview pid=${Process.myPid()} inicioProceso=${Process.getStartElapsedRealtime()}")
        }

        override fun onDestroy() {
            engines -= this
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            log("${tag()} destruir")
            super.onDestroy()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            locked = keyguard.isKeyguardLocked
            log("${tag()} visible=$visible bloqueo=$locked flags=${flagsText()}")
            if (visible) {
                draw()
                if (!isPreview) maybeLocation()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            log("${tag()} superficie ${width}x$height")
            draw()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            draw()
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touches++
                    log("${tag()} toque DOWN x=${event.x.toInt()} y=${event.y.toInt()}")
                }
                MotionEvent.ACTION_UP -> {
                    log("${tag()} toque UP x=${event.x.toInt()} y=${event.y.toInt()}")
                    val slop = 48f * resources.displayMetrics.density
                    val quick = lastUpTime != 0L && event.eventTime - lastUpTime <= DOUBLE_TAP_MS
                    if (quick && hypot(event.x - lastUpX, event.y - lastUpY) <= slop) {
                        doubles++
                        lastUpTime = 0L
                        log("${tag()} DOBLE_TOQUE bloqueo=${keyguard.isKeyguardLocked}")
                        change("DOBLE_TOQUE")
                    } else {
                        lastUpTime = event.eventTime
                        lastUpX = event.x
                        lastUpY = event.y
                    }
                }
            }
            super.onTouchEvent(event)
        }

        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: Bundle?, resultRequested: Boolean): Bundle? {
            log("${tag()} comando $action")
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        override fun onWallpaperFlagsChanged(which: Int) {
            log("${tag()} flagsCambian $which")
        }

        override fun onComputeColors(): WallpaperColors {
            log("${tag()} colores pedidos")
            return WallpaperColors(Color.valueOf(targetColor()), null, null)
        }

        /** Un «cambio»: alterna el tono con un fundido de 600 ms y notifica los colores según el modo. */
        fun change(motivo: String) {
            locked = keyguard.isKeyguardLocked
            fadeFrom = currentColor()
            altTone = !altTone
            fadeStart = SystemClock.uptimeMillis()
            changes++
            totalChanges.incrementAndGet()
            log("${tag()} cambio motivo=$motivo color=${hex(targetColor())}")
            when (SondaPrefs.colorsMode(this@SondaWallpaperService)) {
                ColorsMode.AL_MOMENTO -> {
                    notifyColorsChanged()
                    log("${tag()} colores notificados modo=AL_MOMENTO")
                }
                ColorsMode.AL_APAGAR -> colorsPending = true
            }
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }

        fun onScreenOff() {
            if (colorsPending) {
                colorsPending = false
                notifyColorsChanged()
                log("${tag()} colores notificados modo=AL_APAGAR")
            }
        }

        private fun flagsText(): String =
            if (Build.VERSION.SDK_INT >= 34) wallpaperFlags.toString() else "n/a"

        private fun targetColor(): Int = when {
            locked && altTone -> LOCK_COLOR_B
            locked -> LOCK_COLOR_A
            altTone -> HOME_COLOR_B
            else -> HOME_COLOR_A
        }

        private fun currentColor(): Int {
            if (fadeStart == 0L) return targetColor()
            val t = ((SystemClock.uptimeMillis() - fadeStart).toFloat() / FADE_MS).coerceIn(0f, 1f)
            return blend(fadeFrom, targetColor(), t)
        }

        private fun draw() {
            val holder = surfaceHolder
            val canvas = try {
                holder.lockHardwareCanvas()
            } catch (e: Exception) {
                null
            } ?: return
            try {
                locked = keyguard.isKeyguardLocked
                canvas.drawColor(currentColor())
                val dm = resources.displayMetrics
                val big = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 48f, dm)
                val small = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24f, dm)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val lines = listOf(
                    if (locked) "BLOQUEO" else "INICIO",
                    "motor #$id" + if (isPreview) " (vista previa)" else "",
                    "flags ${flagsText()}",
                    "toques $touches · dobles $doubles",
                    "cambios $changes",
                    clock.format(Date()),
                )
                var y = canvas.height * 0.3f
                lines.forEachIndexed { i, text ->
                    p.textSize = if (i == 0) big else small
                    canvas.drawText(text, 48f, y, p)
                    y += p.textSize * 1.5f
                }
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
            totalFrames.incrementAndGet()
        }
    }

    companion object {
        private const val LOCK_COLOR_A = 0xFFB3261E.toInt()
        private const val LOCK_COLOR_B = 0xFF7A1A14.toInt()
        private const val HOME_COLOR_A = 0xFF1E5AA8.toInt()
        private const val HOME_COLOR_B = 0xFF123A6E.toInt()
        private const val PLAN_B_COLOR = 0xFF1B5E20.toInt()
        private const val FADE_MS = 600L
        private const val DOUBLE_TAP_MS = 300L
        private const val LOCATION_EVERY_MS = 10 * 60 * 1000L
        private const val COUNTERS_EVERY_MS = 60 * 60 * 1000L

        private fun hex(c: Int) = String.format(Locale.US, "#%06X", c and 0xFFFFFF)

        private fun blend(a: Int, b: Int, t: Float): Int {
            fun ch(x: Int, y: Int) = (x + (y - x) * t).toInt()
            return Color.argb(255, ch(Color.red(a), Color.red(b)), ch(Color.green(a), Color.green(b)), ch(Color.blue(a), Color.blue(b)))
        }
    }
}
