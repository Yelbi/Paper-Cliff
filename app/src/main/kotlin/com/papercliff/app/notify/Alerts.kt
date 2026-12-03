package com.papercliff.app.notify

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.papercliff.app.MainActivity
import com.papercliff.app.R
import com.papercliff.app.system.LiveWallpaper

/** Los cuatro avisos. Un id fijo por tipo: si llega otra vez, sustituye al anterior en vez de apilarse. */
object Alerts {
    const val CHANNEL = "avisos"
    private const val ID_NOT_ACTIVE = 1
    private const val ID_BATTERY = 2
    private const val ID_NO_ITEMS = 3
    private const val ID_NO_PERMISSION = 4

    fun ensureChannel(c: Context) {
        c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, c.getString(R.string.alerts_channel), NotificationManager.IMPORTANCE_LOW))
    }

    /** Abre directamente la vista previa del sistema con Paper Cliff. */
    fun notActive(c: Context) =
        post(c, ID_NOT_ACTIVE, R.string.alert_not_active_title, c.getString(R.string.alert_not_active_text), LiveWallpaper.chooserIntent(c))

    fun batteryPaused(c: Context, threshold: Int) =
        post(c, ID_BATTERY, R.string.alert_battery_title, c.getString(R.string.alert_battery_text, threshold), appIntent(c))

    fun noItems(c: Context, name: String) =
        post(c, ID_NO_ITEMS, 0, c.getString(R.string.alert_no_items_text), appIntent(c), c.getString(R.string.alert_no_items_title, name))

    /** Abre la app: Inicio enseña la barra con «Abrir ajustes». */
    fun noPermission(c: Context) =
        post(c, ID_NO_PERMISSION, R.string.banner_no_permission, c.getString(R.string.alert_no_permission_text), appIntent(c))

    private fun appIntent(c: Context) = Intent(c, MainActivity::class.java)

    @SuppressLint("MissingPermission") // areNotificationsEnabled() ya lo comprueba (también POST_NOTIFICATIONS)
    private fun post(c: Context, id: Int, titleRes: Int, text: String, open: Intent, title: String = if (titleRes != 0) c.getString(titleRes) else "") {
        try {
            val nm = NotificationManagerCompat.from(c)
            if (!nm.areNotificationsEnabled()) return
            ensureChannel(c)
            val pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(
                id,
                NotificationCompat.Builder(c, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build(),
            )
        } catch (_: Exception) {
            // Un aviso nunca puede tumbar al motor ni al worker.
        }
    }
}
