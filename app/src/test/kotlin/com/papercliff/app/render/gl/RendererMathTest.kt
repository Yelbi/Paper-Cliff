package com.papercliff.app.render.gl

import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.Transition
import com.papercliff.app.render.applySteps
import com.papercliff.app.render.steps
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererMathTest {
    /** Las matrices empaquetadas, aplicadas como el shader (`mat4 * vec4(rgb, 1)` y recorte), dan lo mismo que la CPU. */
    @Test fun packedSteps_matchApplySteps() {
        val colors = listOf(
            floatArrayOf(1f, 0f, 0f), floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, 0f, 1f), floatArrayOf(1f, 1f, 1f),
            floatArrayOf(0f, 0f, 0f), floatArrayOf(.2f, .5f, .8f), floatArrayOf(.9f, .75f, .1f),
        )
        for (f in FilterName.entries) for (c in colors) {
            assertArrayEquals("${f.name} ${c.toList()}", applySteps(c, f.steps()), likeShader(packSteps(f.steps()), c), 1e-6f)
        }
    }

    /** Zoom suave: la nueva empieza a 1,08 y llega a 1 con ease-out, ampliada alrededor del centro de su recorte. */
    @Test fun softZoom_easesOutAroundCenter() {
        assertEquals(1.08f, transitionScale(Transition.SOFT_ZOOM, 0f), 1e-6f)
        assertEquals(1f, transitionScale(Transition.SOFT_ZOOM, 1f), 1e-6f)
        assertTrue("ease-out: a mitad de tiempo ya hizo más de la mitad", transitionScale(Transition.SOFT_ZOOM, .5f) < 1.02f)
        assertEquals(1f, transitionScale(Transition.FADE, 0f), 0f)
        assertEquals(.5f, transitionMix(Transition.SOFT_ZOOM, .5f), 1e-6f)
        assertEquals(.5f, transitionMix(Transition.FADE, .5f), 1e-6f)
        // Recorte (origen, tamaño) de 0,2..0,6 × 0,1..0,9 ampliado ×2: mismo centro (0,4; 0,5), la mitad de tamaño.
        assertArrayEquals(floatArrayOf(.3f, .3f, .2f, .4f), zoomedRect(floatArrayOf(.2f, .1f, .4f, .8f), 2f), 1e-6f)
    }

    /** Lo que hace el fragment shader con cada capa: cuatro `mat4` por columnas, recortando tras cada una. */
    private fun likeShader(packed: FloatArray, rgb: FloatArray): FloatArray {
        var c = rgb.copyOf()
        for (k in 0 until MAX_STEPS) {
            val m = k * 16
            c = FloatArray(3) { r ->
                (packed[m + r] * c[0] + packed[m + 4 + r] * c[1] + packed[m + 8 + r] * c[2] + packed[m + 12 + r]).coerceIn(0f, 1f)
            }
        }
        return c
    }
}
