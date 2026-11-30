package com.papercliff.app.render.gl

import android.opengl.EGLSurface

/** Una superficie EGL de [EglCore], que se suelta una sola vez con [release]. */
sealed class GlSurface(protected val egl: EglCore, created: EGLSurface) {
    private var surface: EGLSurface? = created

    val eglSurface: EGLSurface
        get() = checkNotNull(surface) { "La superficie ya se liberó" }

    fun makeCurrent() = egl.makeCurrent(eglSurface)

    fun release() {
        surface?.let(egl::releaseSurface)
        surface = null
    }
}

/**
 * La ventana del motor (su `SurfaceHolder`) o la de la vista previa (el `SurfaceTexture` de su `TextureView`).
 * [release] destruye la superficie EGL, no la ventana, que es del sistema o de la vista.
 */
class WindowSurface(egl: EglCore, window: Any) : GlSurface(egl, egl.createWindowSurface(window)) {
    fun swap() = egl.swap(eglSurface)
}

/** Un búfer fuera de pantalla de [width]×[height]: para dibujar sin ventana, como en las pruebas. */
class OffscreenSurface(egl: EglCore, val width: Int, val height: Int) :
    GlSurface(egl, egl.createOffscreen(width, height))
