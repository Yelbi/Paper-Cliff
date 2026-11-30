package com.papercliff.app.render

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GaussianBlurTest {
    @Test fun uniform_unchanged() { val px = IntArray(64) { 0xFF336699.toInt() }; assertArrayEquals(px, gaussianBlur(px, 8, 8, 3f)) }
    @Test fun sigma0_identity() { val px = IntArray(16) { it * 1000 or (0xFF shl 24) }; assertArrayEquals(px, gaussianBlur(px, 4, 4, 0f)) }
    @Test fun point_spreadsSymmetrically() { val px = IntArray(81) { 0xFF000000.toInt() }; px[40] = -1; val o = gaussianBlur(px, 9, 9, 1.5f); assertEquals(o[39], o[41]); assertEquals(o[31], o[49]); assertTrue((o[40] and 0xFF) > (o[39] and 0xFF)) }
    @Test fun sigma_scalesWithSurface() { assertEquals(24f * 1220 / 412, blurSigmaPx(24, 1220), 1e-3f) }
}
