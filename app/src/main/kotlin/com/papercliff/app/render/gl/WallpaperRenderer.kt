package com.papercliff.app.render.gl

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLContext
import android.opengl.GLES20
import android.opengl.GLException
import android.opengl.GLUtils
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.papercliff.app.domain.Transition
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.SrcRect
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs

/** Duración de las transiciones y escala con la que entra la nueva foto en «Zoom suave». */
object TransitionSpec {
    const val FADE_MS = 1100L
    const val ZOOM_MS = 1100L
    const val ZOOM_FROM = 1.08f
}

/**
 * El renderizador compartido: el motor y la vista previa dibujan con él, así que lo que se ve al editar es lo que
 * queda en el teléfono.
 *
 * Dibuja la parte visible de la foto ([RenderFrame.src]) con su filtro y su atenuado, y la transición desde lo que
 * había en pantalla: Fundido (la nueva aparece en [TransitionSpec.FADE_MS] con la `ease` de CSS, como en el
 * prototipo), Corte (inmediato) o Zoom suave (aparece igual, en [TransitionSpec.ZOOM_MS], mientras su escala baja de
 * [TransitionSpec.ZOOM_FROM] a 1 con ease-out). No desenfoca: el bitmap ya llega desenfocado.
 *
 * Se usa en el hilo que tiene actual el contexto EGL, y siempre con el mismo contexto, porque las texturas y el
 * programa son de ese contexto: con otro contexto se crea otro renderizador.
 */
class WallpaperRenderer {
    /** Una imagen ya en la GPU y cómo dibujarla. Las capturas de una transición a medias no tienen bitmap. */
    private class Layer(
        val texture: Int,
        private val source: WeakReference<Bitmap>?,
        private val generation: Int,
        /** Recorte en la textura: origen y tamaño (u, v, du, dv), con (0, 0) arriba a la izquierda. */
        val rect: FloatArray,
        /** Los pasos de color empaquetados con [packSteps]. */
        val steps: FloatArray,
        val dim: Float,
    ) {
        fun shows(b: Bitmap) = source?.get() === b && generation == b.generationId
    }

    private var glContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var program = 0
    private var maxTextureSize = 0
    private var aPos = 0
    private var uFromRect = 0
    private var uToRect = 0
    private var uFromSteps = 0
    private var uToSteps = 0
    private var uFromDim = 0
    private var uToDim = 0
    private var uMix = 0
    private val quad: FloatBuffer = ByteBuffer.allocateDirect(QUAD.size * 4).order(ByteOrder.nativeOrder())
        .asFloatBuffer().apply { put(QUAD); position(0) }

    /** Lo que se muestra o hacia lo que se va. */
    private var to: Layer? = null

    /** Desde lo que se va; solo mientras dura una transición. */
    private var from: Layer? = null
    private var kind = Transition.CUT
    private var startNanos = 0L
    private var lastW = 0
    private var lastH = 0

    /**
     * Solo para pruebas: si no es null, sustituye a `GLUtils.texImage2D` al subir una foto, para provocar un fallo
     * de GL de verdad (textura sin datos y un error de GL). En producción siempre es null.
     */
    @VisibleForTesting
    internal var texImage2DForTest: ((Bitmap) -> Unit)? = null

    /**
     * Pasa a [to]. Con [animate] y una transición que no sea Corte, la transición empieza en [startNanos] desde lo
     * que se ve en ese instante (si otra transición iba a medias, desde esa mezcla, sin saltos). Sin [animate], con
     * Corte o si todavía no se mostraba nada, el cambio es inmediato. El bitmap se sube a la GPU salvo que ya esté
     * (misma instancia y sin cambios), así que la vista previa puede llamar a esto en cada gesto.
     *
     * @throws GLException si la GPU no acepta la textura de la foto (por ejemplo, `GL_OUT_OF_MEMORY`). Entonces no
     * cambia nada: se sigue viendo lo mismo, también una transición en marcha, y otro `show` con el mismo bitmap
     * vuelve a intentar la subida. El motor puede capturarla, anotarla y quedarse con el fondo actual.
     */
    fun show(to: RenderFrame, transition: Transition, animate: Boolean, startNanos: Long) {
        ensureGl()
        require(!to.bitmap.isRecycled) { "El bitmap ya está reciclado" }
        val steps = packSteps(to.steps)
        val old = this.to
        val oldFrom = this.from
        // Primero la textura: si la subida falla, lanza antes de cambiar nada (estado y texturas siguen igual).
        val texture = listOfNotNull(old, oldFrom).firstOrNull { it.shows(to.bitmap) }?.texture ?: upload(to.bitmap)
        val newFrom = if (animate && transition != Transition.CUT && old != null) lookAt(startNanos, old) else null
        val keep = setOfNotNull(newFrom?.texture, texture)
        deleteTextures(listOfNotNull(old?.texture, oldFrom?.texture).filter { it !in keep })
        this.to = Layer(
            texture, WeakReference(to.bitmap), to.bitmap.generationId, rectOf(to.src), steps, to.dim.coerceIn(0f, 1f),
        )
        this.from = newFrom
        this.kind = transition
        this.startNanos = startNanos
    }

    /**
     * Dibuja lo que se ve en [nowNanos] en la superficie actual, de [w]×[h]. Devuelve true mientras dura una
     * transición, es decir, si hay que dibujar también el siguiente fotograma. Sin nada que mostrar, la deja negra.
     */
    fun draw(w: Int, h: Int, nowNanos: Long): Boolean {
        ensureGl()
        lastW = w
        lastH = h
        val cur = to
        if (cur == null) {
            GLES20.glViewport(0, 0, w, h)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            return false
        }
        val prev = from
        if (prev != null && progressAt(nowNanos) >= 1f) {
            from = null
            if (prev.texture != cur.texture) deleteTextures(listOf(prev.texture))
        }
        val f = from
        if (f == null) {
            composite(cur, cur, mix = 1f, scale = 1f, w, h)
            return false
        }
        val p = progressAt(nowNanos)
        composite(f, cur, transitionMix(kind, p), transitionScale(kind, p), w, h)
        return true
    }

    /**
     * Borra las texturas y el programa si su contexto está actual en este hilo; si no, se van al destruir ese
     * contexto (`EglCore.release`). Después se puede volver a usar, con el contexto que esté actual.
     */
    fun release() {
        if (program != 0 && EGL14.eglGetCurrentContext() == glContext) {
            deleteTextures(listOfNotNull(to?.texture, from?.texture))
            GLES20.glDeleteProgram(program)
        }
        to = null
        from = null
        program = 0
        glContext = EGL14.EGL_NO_CONTEXT
        lastW = 0
        lastH = 0
    }

    private fun ensureGl() {
        val current = EGL14.eglGetCurrentContext()
        check(current != EGL14.EGL_NO_CONTEXT) { "WallpaperRenderer necesita un contexto EGL actual en este hilo" }
        if (program != 0) {
            check(current == glContext) { "WallpaperRenderer se creó con otro contexto EGL: hace falta uno por contexto" }
            return
        }
        program = Shaders.program()
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        uFromRect = GLES20.glGetUniformLocation(program, "uFromRect")
        uToRect = GLES20.glGetUniformLocation(program, "uToRect")
        uFromSteps = GLES20.glGetUniformLocation(program, "uFromSteps")
        uToSteps = GLES20.glGetUniformLocation(program, "uToSteps")
        uFromDim = GLES20.glGetUniformLocation(program, "uFromDim")
        uToDim = GLES20.glGetUniformLocation(program, "uToDim")
        uMix = GLES20.glGetUniformLocation(program, "uMix")
        GLES20.glUseProgram(program)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uFromTex"), 0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uToTex"), 1)
        val max = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, max, 0)
        maxTextureSize = max[0]
        glContext = current
    }

    /** Avance de la transición en [t], de 0 a 1. */
    private fun progressAt(t: Long): Float {
        val duration = durationNanos(kind)
        if (duration <= 0L) return 1f
        return ((t - startNanos).toDouble() / duration).coerceIn(0.0, 1.0).toFloat()
    }

    /** Lo que se ve en [t]: la actual [cur], la anterior si la transición aún no empezó o una captura de la mezcla. */
    private fun lookAt(t: Long, cur: Layer): Layer {
        val prev = from ?: return cur
        val p = progressAt(t)
        return when {
            p >= 1f -> cur
            p <= 0f -> prev
            else -> capture(prev, cur, p) ?: cur
        }
    }

    /**
     * Pinta la mezcla de [prev] y [cur] en el avance [p] en una textura del tamaño de la vista, para que sea el
     * punto de partida de la siguiente transición. Sin tamaño conocido o sin framebuffer válido devuelve null.
     */
    private fun capture(prev: Layer, cur: Layer, p: Float): Layer? {
        val w = lastW
        val h = lastH
        if (w <= 0 || h <= 0) return null
        val texture = newTexture()
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null,
        )
        val bound = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, bound, 0)
        val fbo = IntArray(1)
        GLES20.glGenFramebuffers(1, fbo, 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo[0])
        GLES20.glFramebufferTexture2D(
            GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texture, 0,
        )
        val complete = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) == GLES20.GL_FRAMEBUFFER_COMPLETE
        if (complete) composite(prev, cur, transitionMix(kind, p), transitionScale(kind, p), w, h)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, bound[0])
        GLES20.glDeleteFramebuffers(1, fbo, 0)
        if (!complete) {
            Log.w(TAG, "No se pudo capturar la transición a medias: framebuffer incompleto")
            deleteTextures(listOf(texture))
            return null
        }
        // El framebuffer guarda abajo la fila 0: se lee al revés para que lo de arriba siga arriba.
        return Layer(texture, null, 0, FLIPPED, IDENTITY_STEPS, 0f)
    }

    /**
     * Sube [bitmap] a una textura nueva. Lo convierte a ARGB_8888 si viene en otro formato (HARDWARE, RGBA_F16…)
     * y lo reduce si no cabe en la GPU: el recorte va de 0 a 1, así que no cambia. Si la GPU no la acepta (por
     * ejemplo, `GL_OUT_OF_MEMORY`), borra la textura a medias y lanza [GLException].
     */
    private fun upload(bitmap: Bitmap): Int {
        var pixels = bitmap
        try {
            if (pixels.config != Bitmap.Config.ARGB_8888) {
                pixels = checkNotNull(pixels.copy(Bitmap.Config.ARGB_8888, false)) { "No se pudo convertir el bitmap" }
            }
            val longSide = maxOf(pixels.width, pixels.height)
            if (longSide > maxTextureSize) {
                val k = maxTextureSize.toDouble() / longSide
                val w = (pixels.width * k).toInt().coerceAtLeast(1)
                val h = (pixels.height * k).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(pixels, w, h, true)
                if (pixels !== bitmap) pixels.recycle()
                pixels = scaled
            }
            drainGlErrors()
            val texture = newTexture()
            val forTest = texImage2DForTest
            if (forTest != null) forTest(pixels) else GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, pixels, 0)
            val error = GLES20.glGetError()
            if (error != GLES20.GL_NO_ERROR) {
                deleteTextures(listOf(texture))
                val hex = Integer.toHexString(error)
                throw GLException(error, "No se pudo subir la textura de ${pixels.width}×${pixels.height}: 0x$hex")
            }
            return texture
        } finally {
            if (pixels !== bitmap) pixels.recycle()
        }
    }

    /** Vacía los errores de GL pendientes de otras llamadas, para que después solo cuente el de la subida. */
    private fun drainGlErrors() {
        repeat(8) { // hay pocos códigos de error distintos; el tope evita un bucle sin fin
            val pending = GLES20.glGetError()
            if (pending == GLES20.GL_NO_ERROR) return
            Log.w(TAG, "Error de GL pendiente antes de subir una textura: 0x${Integer.toHexString(pending)}")
        }
    }

    private fun newTexture(): Int {
        val id = IntArray(1)
        GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        return id[0]
    }

    private fun deleteTextures(ids: List<Int>) {
        val unique = ids.distinct().toIntArray()
        if (unique.isNotEmpty()) GLES20.glDeleteTextures(unique.size, unique, 0)
    }

    /** Dibuja [a] mezclada con [b] (0 = solo [a], 1 = solo [b]), con [b] ampliada [scale] veces desde su centro. */
    private fun composite(a: Layer, b: Layer, mix: Float, scale: Float, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        // El cuadro tapa toda la vista, pero borrar antes evita que una GPU por mosaicos cargue el fotograma anterior.
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, a.texture)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, b.texture)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform4fv(uFromRect, 1, a.rect, 0)
        GLES20.glUniform4fv(uToRect, 1, zoomedRect(b.rect, scale), 0)
        GLES20.glUniformMatrix4fv(uFromSteps, MAX_STEPS, false, a.steps, 0)
        GLES20.glUniformMatrix4fv(uToSteps, MAX_STEPS, false, b.steps, 0)
        GLES20.glUniform1f(uFromDim, a.dim)
        GLES20.glUniform1f(uToDim, b.dim)
        GLES20.glUniform1f(uMix, mix)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aPos)
    }

    private companion object {
        const val TAG = "PaperCliff"
        val QUAD = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val IDENTITY_STEPS = packSteps(emptyList())
        val FLIPPED = floatArrayOf(0f, 1f, 1f, -1f)
    }
}

/** Duración de la transición en nanosegundos; Corte no dura. */
internal fun durationNanos(kind: Transition): Long = when (kind) {
    Transition.FADE -> TransitionSpec.FADE_MS
    Transition.SOFT_ZOOM -> TransitionSpec.ZOOM_MS
    Transition.CUT -> 0L
} * 1_000_000L

/**
 * Cuánto se ve la nueva con el avance [p] (de 0 a 1). Fundido y Zoom suave siguen la `ease` de CSS, como la
 * opacidad del prototipo (`transition: opacity 1.1s ease`): a mitad de tiempo ya se ve en un 80 %.
 */
internal fun transitionMix(kind: Transition, p: Float): Float = if (kind == Transition.CUT) 1f else cssEase(p)

/** La curva `ease` de CSS, `cubic-bezier(0.25, 0.1, 0.25, 1)`, en el instante [t] (de 0 a 1). */
internal fun cssEase(t: Float): Float = cubicBezier(0.25, 0.1, 0.25, 1.0, t.toDouble()).toFloat()

/**
 * `cubic-bezier(x1, y1, x2, y2)` de CSS en el instante [x] (de 0 a 1): busca el parámetro de la curva cuya x es
 * [x] (Newton y, si no converge, bisección; con x1 y x2 entre 0 y 1 la x crece siempre) y devuelve su y.
 */
internal fun cubicBezier(x1: Double, y1: Double, x2: Double, y2: Double, x: Double): Double {
    if (x <= 0.0) return 0.0
    if (x >= 1.0) return 1.0
    // Cada coordenada es ((a·s + b)·s + c)·s, con el polinomio de Bernstein ya desarrollado.
    val cx = 3 * x1
    val bx = 3 * (x2 - x1) - cx
    val ax = 1 - cx - bx
    val cy = 3 * y1
    val by = 3 * (y2 - y1) - cy
    val ay = 1 - cy - by
    fun curveX(s: Double) = ((ax * s + bx) * s + cx) * s
    fun curveY(s: Double) = ((ay * s + by) * s + cy) * s
    var s = x
    for (i in 0 until 8) {
        val error = curveX(s) - x
        if (abs(error) < 1e-7) return curveY(s)
        val slope = (3 * ax * s + 2 * bx) * s + cx
        if (abs(slope) < 1e-6) break
        s -= error / slope
    }
    var lo = 0.0
    var hi = 1.0
    s = x
    for (i in 0 until 60) {
        val value = curveX(s)
        if (abs(value - x) < 1e-7) break
        if (value < x) lo = s else hi = s
        s = (lo + hi) / 2
    }
    return curveY(s)
}

/** Escala de la nueva con el avance [p]: en Zoom suave baja de [TransitionSpec.ZOOM_FROM] a 1 con ease-out cúbica. */
internal fun transitionScale(kind: Transition, p: Float): Float {
    if (kind != Transition.SOFT_ZOOM) return 1f
    val q = 1f - p
    return TransitionSpec.ZOOM_FROM + (1f - TransitionSpec.ZOOM_FROM) * (1f - q * q * q)
}

/** [rect] (origen y tamaño) ampliado [scale] veces desde su centro: se ve una parte [scale] veces más pequeña. */
internal fun zoomedRect(rect: FloatArray, scale: Float): FloatArray {
    if (scale == 1f) return rect
    val w = rect[2] / scale
    val h = rect[3] / scale
    return floatArrayOf(rect[0] + (rect[2] - w) / 2f, rect[1] + (rect[3] - h) / 2f, w, h)
}

private fun rectOf(src: SrcRect) = floatArrayOf(src.left, src.top, src.right - src.left, src.bottom - src.top)
