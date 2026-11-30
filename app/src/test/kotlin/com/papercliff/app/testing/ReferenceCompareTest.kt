package com.papercliff.app.testing

import java.awt.image.BufferedImage
import java.awt.image.BufferedImage.TYPE_INT_ARGB
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ReferenceCompareTest {
    private fun img(w: Int, h: Int, fill: Int) =
        BufferedImage(w, h, TYPE_INT_ARGB).apply { for (x in 0 until w) for (y in 0 until h) setRGB(x, y, fill) }

    @Test fun identical_isZero() {
        assertEquals(0.0, ReferenceCompare.diffRatio(img(100, 200, -1), img(100, 200, -1), ignoreTopPx = 0, ignoreBottomPx = 0), 0.0)
    }

    @Test fun block_counts() {
        val a = img(100, 200, -1)
        val b = img(100, 200, -1)
        for (x in 40 until 50) for (y in 90 until 100) b.setRGB(x, y, 0xFF000000.toInt())
        assertEquals(100.0 / 20000, ReferenceCompare.diffRatio(a, b, ignoreTopPx = 0, ignoreBottomPx = 0), 1e-9)
    }

    @Test fun onePixelShift_isTolerated() {
        val a = img(100, 200, -1)
        val b = img(100, 200, -1)
        for (y in 0 until 200) { a.setRGB(50, y, 0xFF000000.toInt()); b.setRGB(51, y, 0xFF000000.toInt()) }
        assertEquals(0.0, ReferenceCompare.diffRatio(a, b, ignoreTopPx = 0, ignoreBottomPx = 0), 0.0)
    }

    @Test(expected = IllegalArgumentException::class) fun sizeMismatch_throws() {
        ReferenceCompare.diffRatio(img(10, 10, -1), img(10, 11, -1))
    }

    @Test fun ignoredBands_areNotCounted() {
        val a = img(100, 200, -1)
        val b = img(100, 200, -1)
        for (x in 0 until 100) for (y in 0 until 10) b.setRGB(x, y, 0xFF000000.toInt())
        assertEquals(0.0, ReferenceCompare.diffRatio(a, b, ignoreTopPx = 10, ignoreBottomPx = 0), 0.0)
    }

    @Test fun assertMatches_failsAndWritesDiff() {
        val dir = File(System.getProperty("java.io.tmpdir"), "refcmp-test").apply { mkdirs() }
        val a = File(dir, "a.png"); val e = File(dir, "e.png"); val d = File(dir, "diff.png")
        d.delete()
        val bad = img(100, 200, -1)
        for (x in 0 until 100) for (y in 90 until 130) bad.setRGB(x, y, 0xFF000000.toInt())
        javax.imageio.ImageIO.write(bad, "png", a)
        javax.imageio.ImageIO.write(img(100, 200, -1), "png", e)
        try {
            ReferenceCompare.assertMatches(a, e, maxDiffRatio = 0.04, diffOut = d)
            fail("debía fallar")
        } catch (ex: AssertionError) {
            assertTrue(ex.message!!, ex.message!!.startsWith("a.png: ") && ex.message!!.contains(" > 0.04"))
        }
        assertTrue(d.exists())
        // el mismo archivo contra sí mismo pasa
        ReferenceCompare.assertMatches(e, e, diffOut = d)
    }
}
