package com.papercliff.app.engine

import com.papercliff.app.render.visibleSourceRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tamaño de decodificación en una pantalla de 1220×2712: cubre sin ampliar y el intermedio del códec no pasa de 24 MP. */
class DecodeSizeTest {
    private fun size(iw: Int, ih: Int) = decodeSize(iw, ih, visibleSourceRect(iw, ih, W, H, 100, 50f, 50f, false), W, H)

    /** Lo que decodifica el códec antes de escalar: la foto entera, con el paso entero que saca del tamaño pedido. */
    private fun intermediate(iw: Int, ih: Int, s: Pair<Int, Int>): Long {
        val step = minOf(iw / s.first, ih / s.second)
        return (iw / step).toLong() * (ih / step)
    }

    @Test fun photo12mp_coversWithoutLimit() {
        val s = size(4000, 3000)
        assertEquals(H / 3000f, s.first / 4000f, 1e-3f) // el factor justo para cubrir
        assertTrue("$s", s.second >= H)
        assertTrue(intermediate(4000, 3000, s) <= MAX)
    }

    @Test fun photo50mp_coversAndIntermediateStaysUnder24mp() {
        val s = size(8160, 6120)
        assertEquals(H / 6120f, s.first / 8160f, 1e-3f)
        assertTrue("$s", s.second >= H)
        assertTrue(intermediate(8160, 6120, s) <= MAX)
    }

    /** 64 MP: el factor se limita a 1/ceil(√(64/24)) = 1/2, aunque la panorámica quede algo ampliada. */
    @Test fun panorama64mp_factorLimitedToHalf() {
        val s = size(16000, 4000)
        assertEquals(8000 to 2000, s)
        assertTrue(intermediate(16000, 4000, s) <= MAX)
    }

    private companion object {
        const val W = 1220
        const val H = 2712
        const val MAX = 24_000_000L
    }
}
