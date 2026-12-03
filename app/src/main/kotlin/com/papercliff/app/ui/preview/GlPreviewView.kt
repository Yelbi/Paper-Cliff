package com.papercliff.app.ui.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Transition
import com.papercliff.app.engine.BitmapLoader
import com.papercliff.app.engine.BlurCache
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.SrcRect
import com.papercliff.app.render.blurSigmaPx
import com.papercliff.app.render.gl.EglCore
import com.papercliff.app.render.gl.WallpaperRenderer
import com.papercliff.app.render.gl.WindowSurface
import com.papercliff.app.render.steps
import com.papercliff.app.render.visibleSourceRect
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

data class PreviewSpec(val media: MediaKey, val edit: Edit)

/** Cómo se dibuja la foto de la vista previa. En la app, [GlPreviewView]; las pruebas de la JVM, sin GL, la sustituyen. */
val LocalPreviewSurface: ProvidableCompositionLocal<@Composable (PreviewSpec, Modifier) -> Unit> = staticCompositionLocalOf {
    { spec, modifier -> AndroidView(factory = ::GlPreviewView, modifier = modifier, onRelease = { it.release() }, update = { it.spec = spec }) }
}

/**
 * La foto de la vista previa, dibujada por el mismo [WallpaperRenderer] que el fondo, en su propio hilo, para que lo que
 * se ve sea lo que queda. Guarda la foto entera a tamaño de cubrir la vista y recorta en la GPU, así que un gesto no
 * vuelve a decodificar; el desenfoque se calcula como en el motor (a 1/4) y solo cuando cambia.
 */
class GlPreviewView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private val loader = BitmapLoader(context)
    private val thread = HandlerThread("PaperCliffPreview").apply { start() }
    private val gl = Handler(thread.looper)
    private val queued = AtomicBoolean(false)

    // Solo en el hilo de la vista previa.
    private val renderer = WallpaperRenderer()
    private val blur = BlurCache()
    private var egl: EglCore? = null
    private var window: WindowSurface? = null
    private var w = 0
    private var h = 0
    private var photoKey: List<Any>? = null
    private var photo: Bitmap? = null

    /** Lo que hay que dibujar. Se cambia en el hilo principal y se lee en el de la vista previa. */
    @Volatile var spec: PreviewSpec? = null
        set(value) {
            if (field == value) return
            field = value
            requestRender()
        }

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
        gl.post {
            try {
                window = WindowSurface(egl ?: EglCore().also { egl = it }, st)
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Sin superficie EGL para la vista previa", e)
                return@post
            }
            w = width
            h = height
            render()
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
        gl.post { w = width; h = height; render() }
    }

    /** La superficie EGL se suelta en su hilo antes que la textura; si el hilo ya terminó, `release` ya la soltó. */
    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
        if (!gl.post { window?.release(); window = null; st.release() }) st.release()
        return false
    }

    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit

    /** Al salir de la pantalla: suelta la superficie, las texturas y el contexto en su hilo, y lo termina. */
    fun release() {
        gl.post {
            window?.release()
            window = null
            renderer.release()
            egl?.release()
            egl = null
        }
        thread.quitSafely()
    }

    /** Un solo dibujo pendiente: si llegan gestos mientras se desenfoca, se dibuja solo el último. */
    private fun requestRender() {
        if (queued.compareAndSet(false, true)) gl.post { queued.set(false); render() }
    }

    private fun render() {
        val win = window ?: return
        val s = spec ?: return
        if (w <= 0 || h <= 0) return
        try {
            val p = photoFor(s.media) ?: return
            val e = s.edit
            val blurred = e.blurPx > 0
            val bitmap = if (!blurred) p else {
                // blurSigmaPx da píxeles de la vista, y la foto entera se ve ampliada cover × s: así no crece con el zoom.
                val cover = maxOf(w.toFloat() / p.width, h.toFloat() / p.height)
                blur.blurred(photoKey!!, p, blurSigmaPx(e.blurPx, w) / (cover * e.zoomPct / 100f * 1.06f))
            }
            val src = visibleSourceRect(p.width, p.height, w, h, e.zoomPct, e.panX, e.panY, blurred)
            win.makeCurrent()
            renderer.show(RenderFrame(bitmap, src, e.filter.steps(), e.dimPct / 100f), Transition.CUT, animate = false, startNanos = 0)
            renderer.draw(w, h, 0)
            win.swap()
        } catch (e: RuntimeException) { // GLException, EGL perdido o sin permiso de fotos: se queda lo que se ve
            Log.w(TAG, "No se pudo dibujar la vista previa", e)
        }
    }

    /** La foto entera, a tamaño de cubrir la vista sin ampliarla y en sRGB, como la decodifica el motor; una vez por foto y tamaño. */
    private fun photoFor(m: MediaKey): Bitmap? {
        val key = listOf(m, w, h)
        if (key != photoKey) {
            photoKey = key
            photo = null
            photo = try {
                runBlocking { loader.load(m, w, h) { _, _ -> WHOLE } }
            } catch (e: IOException) {
                Log.w(TAG, "No se pudo decodificar la foto de la vista previa", e)
                null
            }
        }
        return photo
    }

    private companion object {
        const val TAG = "PaperCliff"
        val WHOLE = SrcRect(0f, 0f, 1f, 1f)
    }
}
