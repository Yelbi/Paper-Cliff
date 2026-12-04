package com.papercliff.app.engine

import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.GLES20
import android.opengl.GLException
import android.util.Log
import android.view.Choreographer
import android.view.SurfaceHolder
import com.papercliff.app.domain.Transition
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.gl.EglCore
import com.papercliff.app.render.gl.OffscreenSurface
import com.papercliff.app.render.gl.WallpaperRenderer
import com.papercliff.app.render.gl.WindowSurface
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Dibuja la ventana del motor con el renderizador compartido, en el hilo principal (el del motor). Dibuja un fotograma
 * en cada cambio y, solo mientras dura una transición, uno por vsync con `Choreographer`: con una foto quieta no hay
 * bucle. Antes de tocar GL siempre hace actual su superficie, porque en el mismo hilo puede haber otros contextos.
 */
class RenderLoop {
    private val egl = EglCore()
    private val renderer = WallpaperRenderer()
    private var window: WindowSurface? = null
    private val choreographer = Choreographer.getInstance()
    private val nextFrame = Choreographer.FrameCallback { draw() }

    var width = 0
        private set
    var height = 0
        private set

    /**
     * Superficie nueva o de otro tamaño. Las texturas siguen en el contexto: basta con otra `WindowSurface`. Aquí y en
     * [draw] y [surfaceDestroyed], un fallo de EGL solo se anota: el proceso es a la vez la app y el fondo.
     */
    fun surfaceChanged(holder: SurfaceHolder, w: Int, h: Int) {
        releaseWindow()
        window = try {
            WindowSurface(egl, holder)
        } catch (e: RuntimeException) { // IllegalStateException de EglCore, o IllegalArgumentException con una ventana no válida
            Log.w(TAG, "Sin superficie EGL para el fondo", e)
            null
        }
        width = w
        height = h
        draw()
    }

    /** Suelta la ventana antes de que `onSurfaceDestroyed` vuelva. */
    fun surfaceDestroyed() {
        choreographer.removeFrameCallback(nextFrame)
        releaseWindow()
    }

    private fun releaseWindow() {
        try {
            window?.release()
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo soltar la superficie EGL", e)
        }
        window = null
    }

    /**
     * Pasa a [frame] y lo dibuja. False si no se pudo: sin superficie, o si la GPU no acepta la foto (`GLException`,
     * por ejemplo sin memoria), y entonces se sigue viendo lo de antes.
     */
    fun show(frame: RenderFrame, transition: Transition, animate: Boolean): Boolean {
        val win = window ?: return false
        try {
            win.makeCurrent()
            renderer.show(frame, transition, animate, System.nanoTime())
        } catch (e: GLException) {
            Log.w(TAG, "No se pudo subir la foto: se queda el fondo actual", e)
            return false
        }
        draw()
        return true
    }

    fun draw() {
        val win = window ?: return
        try {
            win.makeCurrent()
            val transitioning = renderer.draw(width, height, System.nanoTime())
            win.swap()
            choreographer.removeFrameCallback(nextFrame)
            if (transitioning) choreographer.postFrameCallback(nextFrame)
        } catch (e: RuntimeException) { // sin contexto o sin ventana: se pierde este fotograma, no el proceso
            Log.w(TAG, "No se pudo dibujar el fondo", e)
        }
    }

    /**
     * [frame] dibujado fuera de pantalla a [w]×[h], igual que en la ventana: para la foto fija del bloqueo y para los
     * colores del sistema. Null si no se pudo.
     */
    fun snapshot(frame: RenderFrame, w: Int, h: Int): Bitmap? {
        val r = WallpaperRenderer() // otro, para no tocar lo que se ve ni una transición en marcha
        var surface: OffscreenSurface? = null
        return try {
            surface = OffscreenSurface(egl, w, h).apply { makeCurrent() }
            r.show(frame, Transition.CUT, animate = false, startNanos = 0)
            r.draw(w, h, 0)
            val pixels = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels)
            val upsideDown = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(pixels) }
            // glReadPixels empieza por la fila de abajo.
            Bitmap.createBitmap(upsideDown, 0, 0, w, h, Matrix().apply { setScale(1f, -1f) }, false)
        } catch (e: RuntimeException) { // GLException, o EGL sin pbuffer
            Log.w(TAG, "No se pudo dibujar el fondo fuera de pantalla", e)
            null
        } finally {
            r.release()
            surface?.release()
        }
    }

    /**
     * Con la ventana ya suelta, `egl.release()` borra también las texturas y el programa. Como en [draw], un fallo de
     * EGL solo se anota, y el del renderizador no impide soltar el contexto.
     */
    fun release() {
        surfaceDestroyed()
        try {
            renderer.release()
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo soltar el renderizador", e)
        }
        try {
            egl.release()
        } catch (e: RuntimeException) {
            Log.w(TAG, "No se pudo soltar el contexto EGL", e)
        }
    }

    private companion object {
        const val TAG = "PaperCliff"
    }
}
