package com.papercliff.app.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditTransformTest {
    @Test fun square_inTallView_centered() { val r = visibleSourceRect(1000, 1000, 412, 892, 100, 50f, 50f, false); assertEquals(0.5f - 412f / 892 / 2, r.left, 1e-3f); assertEquals(0f, r.top, 1e-3f); assertEquals(1f, r.bottom, 1e-3f) }
    @Test fun zoom200_topLeftOrigin_isTopLeftQuarterOfCover() { val r = visibleSourceRect(892, 892, 412, 892, 200, 0f, 0f, false); val full = visibleSourceRect(892, 892, 412, 892, 100, 0f, 0f, false); assertEquals(full.left, r.left, 1e-3f); assertEquals((full.right - full.left) / 2, r.right - r.left, 1e-3f); assertEquals(0.5f, r.bottom, 1e-3f) }
    @Test fun blurred_zoomsBy106() { val a = visibleSourceRect(1000, 2000, 500, 1000, 100, 50f, 50f, false); val b = visibleSourceRect(1000, 2000, 500, 1000, 100, 50f, 50f, true); assertEquals((a.right - a.left) / 1.06f, b.right - b.left, 1e-3f) }
    @Test fun panorama_inTallView() { val r = visibleSourceRect(10000, 1000, 412, 892, 100, 50f, 50f, false); assertTrue(r.right - r.left < 0.05f); assertEquals(0f, r.top, 1e-3f) }
    @Test fun landscapeSurface() { val r = visibleSourceRect(1080, 2340, 2340, 1080, 100, 50f, 50f, false); assertEquals(0f, r.left, 1e-3f); assertEquals(1f, r.right, 1e-3f); assertTrue(r.bottom - r.top < 0.25f) }
}
