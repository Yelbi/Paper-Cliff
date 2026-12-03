package com.papercliff.app.notify

import android.app.NotificationManager
import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    @Test fun notificationsDisabled_postsNothing() {
        shadowOf(nm).setNotificationsEnabled(false)
        Alerts.notActive(ctx)
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }
}
