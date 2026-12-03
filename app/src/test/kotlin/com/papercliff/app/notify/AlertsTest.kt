package com.papercliff.app.notify

import android.app.NotificationManager
import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class AlertsTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val nm get() = ctx.getSystemService(NotificationManager::class.java)

    @Test fun channel_isLowImportance() {
        Alerts.ensureChannel(ctx)
        assertEquals(NotificationManager.IMPORTANCE_LOW, nm.getNotificationChannel("avisos").importance)
    }

    @Test fun sameAlertTwice_replacesInsteadOfStacking() {
        Alerts.batteryPaused(ctx, 20)
        Alerts.batteryPaused(ctx, 20)
        val all = shadowOf(nm).allNotifications
        assertEquals(1, all.size)
        assertEquals("Carrusel en pausa por batería baja", all.single().extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Vuelve a cambiar al cargar o al pasar del 20 %.", all.single().extras.getString(Notification.EXTRA_TEXT))
    }

    @Test fun noItems_namesCarousel() {
        Alerts.noItems(ctx, "Costa")
        assertEquals("«Costa» se quedó sin fotos", shadowOf(nm).allNotifications.single().extras.getString(Notification.EXTRA_TITLE))
    }

    // Spec §6.12: sin permiso de fotos el fondo pasa a liso; el aviso abre la app, cuya barra lleva a «Abrir ajustes».
    @Test fun noPermission_titleText_opensApp() {
        Alerts.noPermission(ctx)
        val n = shadowOf(nm).allNotifications.single()
        assertEquals("Paper Cliff no puede ver tus fotos", n.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Toca para revisar el permiso de fotos.", n.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(MainActivity::class.java.name, shadowOf(n.contentIntent).savedIntent.component?.className)
    }

    @Test fun notificationsDisabled_postsNothing() {
        shadowOf(nm).setNotificationsEnabled(false)
        Alerts.notActive(ctx)
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }
}
