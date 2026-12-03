package com.papercliff.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.papercliff.app.MainActivity
import com.papercliff.app.R
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.core.countdownLabel
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.engine.BitmapLoader
import com.papercliff.app.graph
import com.papercliff.app.render.SrcRect
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.ui.preview.mockRemainingSec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Construye y publica el widget con el carrusel del bloqueo: nombre, foto actual y tiempo hasta el siguiente cambio. */
object WidgetUpdater {
    private const val TAG = "PaperCliff"
    /** La foto cruza un binder (≈1 MB por transacción, compartido): 512 px de lado largo son ≈0,5 MB. */
    private const val IMAGE_PX = 512

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshing = Mutex()

    /**
     * [running] false deja la cuenta quieta en [remainingMs] (cambio pendiente, pausa o batería baja): el
     * `Chronometer` en cuenta atrás seguiría hasta enseñar negativos.
     */
    fun build(context: Context, carouselName: String, image: Bitmap?, remainingMs: Long, active: Boolean, running: Boolean = true): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_next_change)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.widget_root, open)
        // Todo explícito en las dos ramas: updateAppWidget reaplica la vista y lo no fijado se queda como estaba.
        v.setImageViewBitmap(R.id.widget_image, image)
        if (!active) {
            v.setTextViewText(R.id.widget_title, context.getString(R.string.widget_activate))
            for (id in intArrayOf(R.id.widget_carousel, R.id.widget_label, R.id.widget_countdown, R.id.widget_skip)) v.setViewVisibility(id, View.GONE)
            return v
        }
        v.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
        for (id in intArrayOf(R.id.widget_carousel, R.id.widget_label, R.id.widget_countdown, R.id.widget_skip)) v.setViewVisibility(id, View.VISIBLE)
        val skip = PendingIntent.getBroadcast(context, 0, Intent(context, SkipReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.widget_skip, skip)
        v.setTextViewText(R.id.widget_carousel, carouselName)
        val left = remainingMs.coerceAtLeast(0)
        v.setChronometerCountDown(R.id.widget_countdown, true)
        v.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + left, null, running)
        // Parado, el texto fijo: si no, al volver a aplicar la vista el Chronometer restaría el tiempo transcurrido.
        if (!running) v.setTextViewText(R.id.widget_countdown, countdownLabel(left / 1000.0))
        return v
    }

    /** Lo que falta para el próximo cambio del carrusel [c], en ms; 0 sin carrusel. */
    fun remainingMs(c: Carousel?, changedAt: Long?, now: Long): Long = (mockRemainingSec(c, changedAt, now) * 1000).toLong()

    /** Lo que enseña la cuenta atrás: [remainingMs] y si corre. Parada (pendiente, pausa, batería o en 0), nunca baja de ahí. */
    data class Countdown(val remainingMs: Long, val running: Boolean)

    fun countdown(
        c: Carousel?, changedAt: Long?, now: Long, active: Boolean,
        paused: Boolean, pausedRemainingSec: Int, batteryPaused: Boolean, lockPending: Boolean,
    ): Countdown {
        val remaining = when {
            lockPending -> 0L
            paused && pausedRemainingSec >= 0 -> pausedRemainingSec * 1000L
            else -> remainingMs(c, changedAt, now)
        }
        return Countdown(remaining, active && remaining > 0 && !paused && !batteryPaused && !lockPending)
    }

    /** Refresca los widgets sin bloquear a quien llama (el motor, en el hilo principal). Nunca lanza. */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        scope.launch {
            try {
                refresh(app)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo actualizar el widget", e)
            }
        }
    }

    /** De una en una: si no, una actualización con el estado viejo podría llegar la última. */
    internal suspend fun refresh(context: Context): Unit = refreshing.withLock {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, NextChangeWidget::class.java))
        if (ids.isEmpty()) return@withLock
        val g = context.graph()
        val active = LiveWallpaper.isActive(context)
        val ref = g.carousels.observeAssignments().first()[Screen.LOCK] as? ScreenAssignment.CarouselRef
        val carousel = ref?.let { g.carousels.get(it.carouselId) }
        val rotation = carousel?.let { g.carousels.observeRotations().first()[it.id] }
        val settings = g.settings.settings.first()
        val status = g.engineHub.status.value
        val now = SystemClockSource.now()
        val cd = countdown(carousel, rotation?.lastChangeAt, now, active, settings.paused, settings.pausedRemainingSec, status.batteryPaused, Screen.LOCK in status.pending)
        val image = if (!active) null else (rotation?.let(Rotation::current) ?: carousel?.items?.firstOrNull())?.let { key ->
            try {
                BitmapLoader(context).load(key, IMAGE_PX, IMAGE_PX) { _, _ -> SrcRect(0f, 0f, 1f, 1f) }?.capped()
            } catch (e: Exception) {
                Log.w(TAG, "Sin foto para el widget", e)
                null
            }
        }
        manager.updateAppWidget(ids, build(context, carousel?.name.orEmpty(), image, cd.remainingMs, active, cd.running))
    }

    /** Una panorámica decodificada para cubrir 512×512 puede pasar de 512 px de largo: se reduce el lado largo. */
    private fun Bitmap.capped(): Bitmap {
        val long = maxOf(width, height)
        if (long <= IMAGE_PX) return this
        val f = IMAGE_PX.toFloat() / long
        return Bitmap.createScaledBitmap(this, (width * f).toInt().coerceAtLeast(1), (height * f).toInt().coerceAtLeast(1), true)
    }
}
