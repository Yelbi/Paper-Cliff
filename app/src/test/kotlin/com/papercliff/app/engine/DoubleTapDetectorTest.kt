package com.papercliff.app.engine

import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_UP
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleTapDetectorTest {
    private val d = DoubleTapDetector(slopPx = 48f)

    /** Un toque en (x, 0); devuelve lo que dice el detector en su UP. */
    private fun tap(x: Float, down: Long, up: Long): Boolean { d.onTouch(ACTION_DOWN, x, 0f, down); return d.onTouch(ACTION_UP, x, 0f, up) }

    @Test fun twoQuickTaps_true() { assertFalse(tap(100f, 0, 50)); assertTrue(tap(100f, 150, 200)) }
    @Test fun slowTaps_false() { assertFalse(tap(100f, 0, 50)); assertFalse(tap(100f, 400, 450)) }
    @Test fun farApart_false() { assertFalse(tap(100f, 0, 50)); assertFalse(tap(200f, 150, 200)) }
    @Test fun longPressThenTap_false() { assertFalse(tap(100f, 0, 600)); assertFalse(tap(100f, 650, 700)) }
}
