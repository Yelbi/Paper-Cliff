package com.papercliff.app.render.gl

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.util.Log

/**
 * Pantalla, configuración (RGBA de 8 bits, sin profundidad) y contexto EGL para OpenGL ES 2.0.
 *
 * Se usa en un solo hilo, el que dibuja: el del motor o el de la vista previa. Ese hilo hace actual una
 * superficie con [makeCurrent] antes de usar `WallpaperRenderer`. En Android la pantalla EGL cuenta sus
 * inicializaciones, así que [release] no afecta a los otros contextos del proceso (la interfaz, la vista previa y
 * el motor comparten proceso).
 */
class EglCore {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null

    init {
        val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (d == null || d == EGL14.EGL_NO_DISPLAY) throw eglFailure("eglGetDisplay")
        val version = IntArray(2)
        if (!EGL14.eglInitialize(d, version, 0, version, 1)) throw eglFailure("eglInitialize")
        try {
            // Ventana y pbuffer con la misma configuración; si no hay ninguna así, solo ventana.
            val c = chooseConfig(d, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT)
                ?: chooseConfig(d, EGL14.EGL_WINDOW_BIT)
                ?: throw eglFailure("eglChooseConfig")
            val ctx = EGL14.eglCreateContext(
                d, c, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0,
            )
            if (ctx == null || ctx == EGL14.EGL_NO_CONTEXT) throw eglFailure("eglCreateContext")
            display = d
            config = c
            context = ctx
        } catch (e: RuntimeException) {
            EGL14.eglTerminate(d)
            throw e
        }
    }

    /** Hace actual [surface] (para dibujar y leer) con este contexto en el hilo que llama. */
    fun makeCurrent(surface: EGLSurface) {
        val d = alive()
        if (!EGL14.eglMakeCurrent(d, surface, surface, context)) throw eglFailure("eglMakeCurrent")
    }

    /** Deja el hilo sin contexto ni superficie actual. */
    fun makeNothingCurrent() {
        val d = alive()
        if (!EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)) {
            throw eglFailure("eglMakeCurrent(ninguna)")
        }
    }

    /**
     * Superficie de ventana para un `Surface`, un `SurfaceHolder` (el del motor) o un `SurfaceTexture` (el del
     * `TextureView` de la vista previa). La ventana sigue siendo de quien la dio.
     */
    fun createWindowSurface(surface: Any): EGLSurface {
        val d = alive()
        val s = EGL14.eglCreateWindowSurface(d, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        if (s == null || s == EGL14.EGL_NO_SURFACE) throw eglFailure("eglCreateWindowSurface")
        return s
    }

    /** Búfer fuera de pantalla (pbuffer) de [w]×[h] píxeles. */
    fun createOffscreen(w: Int, h: Int): EGLSurface {
        require(w > 0 && h > 0) { "Tamaño no válido: ${w}×$h" }
        val d = alive()
        val s = EGL14.eglCreatePbufferSurface(
            d, config, intArrayOf(EGL14.EGL_WIDTH, w, EGL14.EGL_HEIGHT, h, EGL14.EGL_NONE), 0,
        )
        if (s == null || s == EGL14.EGL_NO_SURFACE) throw eglFailure("eglCreatePbufferSurface")
        return s
    }

    /**
     * Presenta lo dibujado en [surface]. Si falla (la ventana ya no existe o se perdió el contexto) solo lo anota
     * en el registro: el motor vuelve a crear la superficie cuando el sistema le da otra, y un fallo aquí no debe
     * tumbar el fondo.
     */
    fun swap(surface: EGLSurface) {
        val d = alive()
        if (!EGL14.eglSwapBuffers(d, surface)) {
            Log.w(TAG, "eglSwapBuffers falló: 0x${Integer.toHexString(EGL14.eglGetError())}")
        }
    }

    /**
     * Destruye [surface]. Si es la actual en este hilo, antes deja el hilo sin contexto, para que la ventana se
     * suelte en el momento (el motor tiene que soltarla antes de volver de `onSurfaceDestroyed`).
     */
    fun releaseSurface(surface: EGLSurface) {
        if (display == EGL14.EGL_NO_DISPLAY) return
        if (EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW) == surface) makeNothingCurrent()
        EGL14.eglDestroySurface(display, surface)
    }

    /** Destruye el contexto (con él, las texturas y el programa del renderizador). Se puede llamar más de una vez. */
    fun release() {
        if (display == EGL14.EGL_NO_DISPLAY) return
        if (EGL14.eglGetCurrentContext() == context) {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        }
        EGL14.eglDestroyContext(display, context)
        // Suelta el estado EGL del hilo, salvo que el hilo esté usando otro contexto.
        if (EGL14.eglGetCurrentContext() == EGL14.EGL_NO_CONTEXT) EGL14.eglReleaseThread()
        EGL14.eglTerminate(display)
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        config = null
    }

    private fun alive(): EGLDisplay {
        check(display != EGL14.EGL_NO_DISPLAY) { "EglCore ya liberado" }
        return display
    }

    private fun chooseConfig(d: EGLDisplay, surfaceType: Int): EGLConfig? {
        val attribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, surfaceType,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        if (!EGL14.eglChooseConfig(d, attribs, 0, configs, 0, 1, count, 0) || count[0] == 0) return null
        return configs[0]
    }

    private fun eglFailure(op: String) =
        IllegalStateException("$op falló: 0x${Integer.toHexString(EGL14.eglGetError())}")

    private companion object {
        const val TAG = "PaperCliff"
    }
}
