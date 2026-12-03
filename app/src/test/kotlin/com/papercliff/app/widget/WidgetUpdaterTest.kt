package com.papercliff.app.widget

import android.content.Context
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

    @Test fun running_false_stillBuilds() {
        val v = WidgetUpdater.build(ctx, "A", null, 5_000, active = true, running = false).apply(ctx, FrameLayout(ctx))
        assertTrue(v.findViewById<Chronometer>(R.id.widget_countdown).isCountDown)
    }

    @Test fun remainingMs_neverNegative() {
        assertEquals(0L, WidgetUpdater.remainingMs(null, null, 0))
    }
}
