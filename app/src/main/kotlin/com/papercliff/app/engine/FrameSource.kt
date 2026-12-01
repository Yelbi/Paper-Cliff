package com.papercliff.app.engine

import android.graphics.Bitmap
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.blurSigmaPx
import com.papercliff.app.render.steps
import com.papercliff.app.render.visibleSourceRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class LoadedFrame(val media: MediaKey, val frame: RenderFrame)

/**
 * Prepara el fondo de cada pantalla para el renderizador: la foto actual al tamaño de la superficie, con su edición
 * (encuadre, filtro, desenfoque y atenuado). No necesita superficie. En memoria guarda solo la foto actual y la
 * siguiente de cada pantalla, decodificadas.
 */
class FrameSource(
    private val repo: CarouselRepository,
    private val edits: EditRepository,
    private val images: ImageSource,
    private val blur: BlurCache,
) {
    private class Decoded(val media: MediaKey, val w: Int, val h: Int, val bitmap: Bitmap)

    /** La actual (false) y la siguiente (true) de cada pantalla. */
    private val kept = mutableMapOf<Pair<Screen, Boolean>, Decoded>()

    /**
     * El fondo actual de [screen]. Si la foto ya no existe, la quita del carrusel (`dropMissing`) y prueba con la
     * siguiente; si no queda ninguna, null. Sin permiso, la `SecurityException` sale y no se quita nada.
     */
    suspend fun current(screen: Screen, w: Int, h: Int, homeBlur: Boolean): LoadedFrame? {
        val tried = mutableSetOf<MediaKey>()
        while (true) {
            val m = repo.current(screen) ?: return null
            if (!tried.add(m)) return null // dropMissing no la quitó (una foto fija, sin carrusel): no hay otra
            val bitmap = decode(screen to false, m, w, h)
            if (bitmap != null) return LoadedFrame(m, frame(m, bitmap, w, h, homeBlur))
            repo.dropMissing(carouselOf(screen) ?: return null, m)
        }
    }

    /** Deja decodificada la siguiente foto de [screen], la que mostrará el próximo cambio. */
    suspend fun preloadNext(screen: Screen, w: Int, h: Int) {
        val c = repo.get(carouselOf(screen) ?: return) ?: return
        val state = repo.observeRotations().first()[c.id] ?: return
        val next = Rotation.upcoming(state, repo.resolvedItems(c), c.rhythm.order, 1).firstOrNull() ?: return
        decode(screen to true, next, w, h)
    }

    private suspend fun carouselOf(screen: Screen): Long? =
        (repo.observeAssignments().first()[screen] as? ScreenAssignment.CarouselRef)?.carouselId

    private suspend fun decode(slot: Pair<Screen, Boolean>, m: MediaKey, w: Int, h: Int): Bitmap? {
        val d = kept.values.firstOrNull { it.media == m && it.w == w && it.h == h }
            ?: Decoded(m, w, h, images.load(m, w, h) ?: return null)
        kept[slot] = d
        return d.bitmap
    }

    private suspend fun frame(m: MediaKey, src: Bitmap, w: Int, h: Int, homeBlur: Boolean): RenderFrame {
        val e = edits.get(m)
        val px = if (homeBlur) maxOf(e.blurPx, HOME_BLUR_PX) else e.blurPx
        val bitmap = if (px == 0) src else {
            // blurSigmaPx da píxeles de la superficie, y la foto se ve ampliada `cover` veces (object-fit: cover).
            val cover = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            withContext(Dispatchers.Default) { blur.blurred(m, src, blurSigmaPx(px, w) / cover) }
        }
        val rect = visibleSourceRect(src.width, src.height, w, h, e.zoomPct, e.panX, e.panY, blurred = px > 0)
        return RenderFrame(bitmap, rect, e.filter.steps(), e.dimPct / 100f)
    }

    private companion object {
        /** «Desenfocar en el inicio». */
        const val HOME_BLUR_PX = 12
    }
}
