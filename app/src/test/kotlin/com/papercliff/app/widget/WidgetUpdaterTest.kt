package com.papercliff.app.widget

import android.content.Context
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetUpdaterTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun build_showsNameAndCountdown() {
        val v = WidgetUpdater.build(ctx, "Costa al amanecer", null, 462_000, active = true).apply(ctx, FrameLayout(ctx))
        assertEquals("Costa al amanecer", v.findViewById<TextView>(R.id.widget_carousel).text)
        assertEquals("PAPER CLIFF", v.findViewById<TextView>(R.id.widget_title).text)
        assertTrue(v.findViewById<Chronometer>(R.id.widget_countdown).isCountDown)
    }

    @Test fun inactive_showsActivate() {
        val v = WidgetUpdater.build(ctx, "", null, 0, active = false).apply(ctx, FrameLayout(ctx))
        assertEquals("Activa Paper Cliff como fondo", v.findViewById<TextView>(R.id.widget_title).text)
    }

    @Test fun stopped_showsFixedText() {
        val v = WidgetUpdater.build(ctx, "A", null, 5_000, active = true, running = false).apply(ctx, FrameLayout(ctx))
        assertEquals("00:05", v.findViewById<TextView>(R.id.widget_countdown).text.toString())
    }

    @Test fun inactiveThenActive_restoresEverything() {
        val parent = FrameLayout(ctx)
        val view = WidgetUpdater.build(ctx, "", null, 0, active = false).apply(ctx, parent)
        WidgetUpdater.build(ctx, "Costa", null, 462_000, active = true).reapply(ctx, view)
        assertEquals("PAPER CLIFF", view.findViewById<TextView>(R.id.widget_title).text)
        for (id in intArrayOf(R.id.widget_carousel, R.id.widget_label, R.id.widget_countdown, R.id.widget_skip)) assertEquals(View.VISIBLE, view.findViewById<View>(id).visibility)
    }

    private fun cd(paused: Boolean = false, left: Int = -1, battery: Boolean = false, pending: Boolean = false, active: Boolean = true) =
        WidgetUpdater.countdown(null, null, 0, active, paused, left, battery, pending)

    @Test fun countdown_runsNormally() = assertTrue(cd().running)
    @Test fun countdown_pendingStopsAtZero() = assertEquals(WidgetUpdater.Countdown(0, false), cd(pending = true))
    @Test fun countdown_pausedKeepsRemaining() = assertEquals(WidgetUpdater.Countdown(90_000, false), cd(paused = true, left = 90))
    @Test fun countdown_batteryStops() = assertFalse(cd(battery = true).running)
    @Test fun countdown_inactiveStops() = assertFalse(cd(active = false).running)

    @Test fun remainingMs_neverNegative() {
        assertEquals(0L, WidgetUpdater.remainingMs(null, null, 0))
    }
}
