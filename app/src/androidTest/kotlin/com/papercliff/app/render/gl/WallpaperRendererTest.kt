package com.papercliff.app.render.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.Transition
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.SrcRect
import com.papercliff.app.render.applySteps
import com.papercliff.app.render.steps
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** Dibuja en un búfer fuera de pantalla de 4×4 y lee los píxeles con `glReadPixels`. */
@RunWith(AndroidJUnit4::class)
class WallpaperRendererTest {
    private lateinit var egl: EglCore
    private lateinit var surface: OffscreenSurface
    private lateinit var renderer: WallpaperRenderer

    @Before fun setUp() {
        egl = EglCore()
        surface = OffscreenSurface(egl, W, H)
        surface.makeCurrent()
        renderer = WallpaperRenderer()
    }

    @After fun tearDown() {
        renderer.release()
        surface.release()
        egl.release()
    }

    @Test fun mono_matchesCpuReference() { val px = renderSolid(0xFFFF0000, FilterName.MONO.steps(), dim = 0f); val exp = applySteps(floatArrayOf(1f, 0f, 0f), FilterName.MONO.steps()); assertRgbNear(exp, px, 2) }
    @Test fun dim30() { assertRgbNear(floatArrayOf(.7f, .7f, .7f), renderSolid(0xFFFFFFFF, emptyList(), dim = .3f), 2) }
    // El plan esperaba 0,5 (curva lineal); el Fundido sigue la `ease` de CSS del prototipo: a mitad de tiempo, 0,8024.
    @Test fun fadeHalfway_mixes() { assertRgbNear(floatArrayOf(1f - EASE_HALF, 0f, EASE_HALF), renderFade(0xFFFF0000, 0xFF0000FF, elapsedMs = 550), 3) }
    @Test fun cut_isImmediate() { assertRgbNear(floatArrayOf(0f, 0f, 1f), renderTransition(0xFFFF0000, 0xFF0000FF, Transition.CUT, elapsedMs = 0), 1) }
    @Test fun srcRect_cropsLeftHalf() { assertRgbNear(floatArrayOf(0f, 0f, 0f), renderSplit(left = 0xFF000000, right = 0xFFFFFFFF, src = SrcRect(0f, 0f, .5f, 1f)), 1) }

    /**
     * Los seis filtros con 16 colores, un píxel de la foto por píxel de la vista: la GPU da lo mismo que `applySteps`,
     * con los pasos en orden y el recorte después de cada uno (con rojo y Mono ese recorte nunca llega a actuar).
     * Usa siempre el mismo bitmap, así que también prueba que la textura se reutiliza con otros pasos.
     */
    @Test fun allFilters_matchCpuReference() {
        val colors = intArrayOf(
            0x000000, 0xFFFFFF, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0x00FFFF, 0xFF00FF,
            0x0D80E6, 0xE61A0D, 0x808080, 0x33CC4D, 0xF2E633, 0x1A1A26, 0x994DCC, 0xFA9966,
        )
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        colors.forEachIndexed { i, c -> b.setPixel(i % W, i / W, c or 0xFF000000.toInt()) }
        for (f in FilterName.entries) {
            renderer.show(frame(b, f.steps()), Transition.CUT, animate = false, startNanos = 0)
            renderer.draw(W, H, 0)
            val px = readPixels()
            colors.forEachIndexed { i, c ->
                val rgb = floatArrayOf((c shr 16 and 0xFF) / 255f, (c shr 8 and 0xFF) / 255f, (c and 0xFF) / 255f)
                // La fila y de la foto (desde arriba) es la fila H − 1 − y de glReadPixels (desde abajo).
                val read = px[(H - 1 - i / W) * W + i % W]
                assertRgbNear(applySteps(rgb, f.steps()), listOf(read), 2, "${f.name} #%06X".format(c))
            }
        }
    }

    /** `draw` devuelve true justo mientras dura la transición; Corte y `animate = false` son inmediatos. */
    @Test fun draw_isTrueOnlyWhileTransitioning() {
        var t = T0
        renderer.show(frame(solid(RED)), Transition.FADE, animate = true, startNanos = t)
        assertFalse("la primera foto no tiene de dónde fundirse", renderer.draw(W, H, t))

        t += SECOND
        renderer.show(frame(solid(BLUE)), Transition.FADE, animate = true, startNanos = t)
        assertTrue(renderer.draw(W, H, t))
        assertTrue(renderer.draw(W, H, t + (TransitionSpec.FADE_MS - 1) * MS))
        assertFalse(renderer.draw(W, H, t + TransitionSpec.FADE_MS * MS))
        assertRgbNear(floatArrayOf(0f, 0f, 1f), readPixels(), 1)

        t += 2 * SECOND
        renderer.show(frame(solid(RED)), Transition.SOFT_ZOOM, animate = true, startNanos = t)
        assertTrue(renderer.draw(W, H, t + (TransitionSpec.ZOOM_MS - 1) * MS))
        assertFalse(renderer.draw(W, H, t + TransitionSpec.ZOOM_MS * MS))
        assertRgbNear(floatArrayOf(1f, 0f, 0f), readPixels(), 1)

        t += 2 * SECOND
        renderer.show(frame(solid(GREEN)), Transition.CUT, animate = true, startNanos = t)
        assertFalse(renderer.draw(W, H, t))
        assertRgbNear(floatArrayOf(0f, 1f, 0f), readPixels(), 1)

        t += SECOND
        renderer.show(frame(solid(BLUE)), Transition.FADE, animate = false, startNanos = t)
        assertFalse(renderer.draw(W, H, t))
        assertRgbNear(floatArrayOf(0f, 0f, 1f), readPixels(), 1)
    }

    /** Un `show` a mitad de un fundido parte de lo que hay en pantalla (la mezcla), sin saltos. */
    @Test fun showMidTransition_startsFromWhatIsOnScreen() {
        val half = TransitionSpec.FADE_MS / 2 * MS
        renderer.show(frame(solid(RED)), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        renderer.show(frame(solid(BLUE)), Transition.FADE, animate = true, startNanos = T0)
        renderer.draw(W, H, T0 + half)
        val onScreen = floatArrayOf(1f - EASE_HALF, 0f, EASE_HALF)
        assertRgbNear(onScreen, readPixels(), 3)

        renderer.show(frame(solid(GREEN)), Transition.FADE, animate = true, startNanos = T0 + half)
        assertTrue(renderer.draw(W, H, T0 + half))
        assertRgbNear(onScreen, readPixels(), 3)
        assertTrue(renderer.draw(W, H, T0 + 2 * half))
        // A mitad de la nueva: la captura (1 − E, 0, E) se funde hacia el verde con la misma E.
        val e = EASE_HALF
        assertRgbNear(floatArrayOf((1f - e) * (1f - e), e, e * (1f - e)), readPixels(), 3)
        assertFalse(renderer.draw(W, H, T0 + 3 * half))
        assertRgbNear(floatArrayOf(0f, 1f, 0f), readPixels(), 1)
    }

    /** Lo de arriba de la foto queda arriba en pantalla, también en la captura de una transición a medias. */
    @Test fun topOfImage_staysOnTop() {
        val half = TransitionSpec.FADE_MS / 2 * MS
        val topRedBottomBlue = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) for (x in 0 until 64) topRedBottomBlue.setPixel(x, y, (if (y < 32) RED else BLUE).toInt())
        renderer.show(frame(topRedBottomBlue), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        var px = readPixels() // glReadPixels empieza por la fila de abajo
        assertRgbNear(floatArrayOf(0f, 0f, 1f), px.subList(0, W * H / 2), 1)
        assertRgbNear(floatArrayOf(1f, 0f, 0f), px.subList(W * H / 2, W * H), 1)

        renderer.show(frame(solid(GREEN)), Transition.FADE, animate = true, startNanos = T0)
        renderer.draw(W, H, T0 + half)
        renderer.show(frame(solid(GREEN)), Transition.FADE, animate = true, startNanos = T0 + half)
        renderer.draw(W, H, T0 + half)
        px = readPixels()
        assertRgbNear(floatArrayOf(0f, EASE_HALF, 1f - EASE_HALF), px.subList(0, W * H / 2), 3)
        assertRgbNear(floatArrayOf(1f - EASE_HALF, EASE_HALF, 0f), px.subList(W * H / 2, W * H), 3)
    }

    /**
     * Si la GPU no acepta la foto nueva, `show` lanza GLException y no cambia nada: el fundido en marcha sigue (no se
     * funde a negro) y otro `show` con el mismo bitmap la vuelve a subir, en vez de reutilizar una textura sin datos.
     */
    @Test fun uploadFailure_keepsWhatIsOnScreen_andRetries() {
        val half = TransitionSpec.FADE_MS / 2 * MS
        val onScreen = floatArrayOf(1f - EASE_HALF, 0f, EASE_HALF)
        renderer.show(frame(solid(RED)), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        renderer.show(frame(solid(BLUE)), Transition.FADE, animate = true, startNanos = T0)
        renderer.draw(W, H, T0 + half)

        // Una subida que falla de verdad: tamaño negativo → GL_INVALID_VALUE y textura sin datos, como sin memoria.
        renderer.texImage2DForTest = {
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, -1, -1, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
            )
        }
        val green = solid(GREEN)
        assertThrows(GLException::class.java) {
            renderer.show(frame(green), Transition.FADE, animate = true, startNanos = T0 + half)
        }
        assertTrue("sigue el fundido a azul", renderer.draw(W, H, T0 + half))
        assertRgbNear(onScreen, readPixels(), 3)
        assertFalse(renderer.draw(W, H, T0 + 2 * half))
        assertRgbNear(floatArrayOf(0f, 0f, 1f), readPixels(), 1)

        renderer.texImage2DForTest = null
        renderer.show(frame(green), Transition.CUT, animate = false, startNanos = T0 + 3 * half)
        assertFalse(renderer.draw(W, H, T0 + 3 * half))
        assertRgbNear(floatArrayOf(0f, 1f, 0f), readPixels(), 1)
    }

    /** Un error de GL que ya estaba pendiente, de otra llamada, no se le atribuye a la subida de la foto. */
    @Test fun pendingGlError_isNotBlamedOnUpload() {
        GLES20.glEnable(0) // una capacidad que no existe: deja pendiente GL_INVALID_ENUM
        renderer.show(frame(solid(RED)), Transition.CUT, animate = false, startNanos = 0)
        assertFalse(renderer.draw(W, H, 0))
        assertRgbNear(floatArrayOf(1f, 0f, 0f), readPixels(), 1)
    }

    private fun renderSolid(color: Long, steps: List<FloatArray>, dim: Float): List<IntArray> {
        renderer.show(frame(solid(color), steps, dim), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        return readPixels()
    }

    private fun renderFade(from: Long, to: Long, elapsedMs: Long): List<IntArray> =
        renderTransition(from, to, Transition.FADE, elapsedMs)

    /** Muestra [from], la dibuja y pasa a [to] con [transition]; lee lo que se ve [elapsedMs] después. */
    private fun renderTransition(from: Long, to: Long, transition: Transition, elapsedMs: Long): List<IntArray> {
        renderer.show(frame(solid(from)), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        renderer.show(frame(solid(to)), transition, animate = true, startNanos = T0)
        renderer.draw(W, H, T0 + elapsedMs * MS)
        return readPixels()
    }

    /** Una imagen con la mitad izquierda [left] y la derecha [right], recortada a [src]. */
    private fun renderSplit(left: Long, right: Long, src: SrcRect): List<IntArray> {
        // 64 px de ancho: el filtrado bilineal de la vista de 4 px no llega a mezclar el borde entre las mitades.
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) for (x in 0 until 64) b.setPixel(x, y, (if (x < 32) left else right).toInt())
        renderer.show(frame(b, src = src), Transition.CUT, animate = false, startNanos = 0)
        renderer.draw(W, H, 0)
        return readPixels()
    }

    private fun frame(b: Bitmap, steps: List<FloatArray> = emptyList(), dim: Float = 0f, src: SrcRect = FULL) =
        RenderFrame(b, src, steps, dim)

    private fun solid(color: Long): Bitmap =
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toInt()) }

    /** Los W×H píxeles como [r, g, b] de 0 a 255. */
    private fun readPixels(): List<IntArray> {
        val buf = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder())
        GLES20.glReadPixels(0, 0, W, H, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        assertEquals(GLES20.GL_NO_ERROR, GLES20.glGetError())
        return List(W * H) { i -> IntArray(3) { c -> buf.get(i * 4 + c).toInt() and 0xFF } }
    }

    /** Todos los píxeles a [tol] niveles (de 255) o menos del color esperado [exp] (de 0 a 1). */
    private fun assertRgbNear(exp: FloatArray, px: List<IntArray>, tol: Int, what: String = "") {
        val want = FloatArray(3) { exp[it] * 255f }
        val off = px.withIndex().filter { (_, p) -> (0..2).any { c -> abs(p[c] - want[c]) > tol } }
        assertTrue(
            "$what: se esperaba ${want.toList()} ±$tol en los ${px.size} píxeles; distintos: " +
                off.joinToString { (i, p) -> "#$i=${p.toList()}" },
            off.isEmpty(),
        )
    }

    private companion object {
        const val W = 4
        const val H = 4
        const val MS = 1_000_000L
        const val SECOND = 1_000 * MS
        const val T0 = 5 * SECOND
        const val RED = 0xFFFF0000
        const val GREEN = 0xFF00FF00
        const val BLUE = 0xFF0000FF

        /** CSS `ease`, `cubic-bezier(0.25, 0.1, 0.25, 1)`, a mitad de tiempo (calculado aparte, por bisección). */
        const val EASE_HALF = .8024f
        val FULL = SrcRect(0f, 0f, 1f, 1f)
    }
}
