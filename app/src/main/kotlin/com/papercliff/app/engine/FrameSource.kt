package com.papercliff.app.engine

import android.graphics.Bitmap
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.render.RenderFrame
import com.papercliff.app.render.SrcRect
import com.papercliff.app.render.blurSigmaPx
import com.papercliff.app.render.steps
import com.papercliff.app.render.visibleSourceRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class LoadedFrame(val media: MediaKey, val frame: RenderFrame)

/** «Desenfocar en el inicio»: el desenfoque mínimo de la pantalla de inicio. */
internal const val HOME_BLUR_PX = 12

/** El desenfoque con el que se dibuja [e]: con «Desenfocar en el inicio» ([homeBlur]), al menos [HOME_BLUR_PX]. La vista previa usa este mismo. */
internal fun blurPx(e: Edit, homeBlur: Boolean) = if (homeBlur) maxOf(e.blurPx, HOME_BLUR_PX) else e.blurPx

/**
 * Prepara el fondo de cada pantalla para el renderizador: la parte visible de la foto actual (su encuadre) al tamaño de
 * la superficie, con su filtro, desenfoque y atenuado. No necesita superficie. En memoria guarda solo la foto actual y
 * la siguiente de cada pantalla, decodificadas.
 */
class FrameSource(
    private val repo: CarouselRepository,
    private val edits: EditRepository,
    private val images: ImageSource,
    private val blur: BlurCache,
) {
    /** Una foto decodificada. [key] es lo que decide el bitmap: la foto, la superficie y la región visible. */
    private class Decoded(val key: List<Any>, val bitmap: Bitmap)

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
            val e = edits.get(m)
            val px = blurPx(e, homeBlur)
            val d = decode(screen to false, m, e, px > 0, w, h)
            if (d != null) return LoadedFrame(m, frame(d, e, px, w, h))
            repo.dropMissing(carouselOf(screen) ?: return null, m)
        }
    }

    /** Deja decodificada, con su propia edición, la siguiente foto de [screen]: la que mostrará el próximo cambio. */
    suspend fun preloadNext(screen: Screen, w: Int, h: Int) {
        val c = repo.get(carouselOf(screen) ?: return) ?: return
        val state = repo.observeRotations().first()[c.id] ?: return
        val next = Rotation.upcoming(state, repo.resolvedItems(c), c.rhythm.order, 1).firstOrNull() ?: return
        val e = edits.get(next)
        decode(screen to true, next, e, blurPx(e, screen == Screen.HOME && c.blurOnHome) > 0, w, h)
    }

    private suspend fun carouselOf(screen: Screen): Long? =
        (repo.observeAssignments().first()[screen] as? ScreenAssignment.CarouselRef)?.carouselId

    private suspend fun decode(
        slot: Pair<Screen, Boolean>, m: MediaKey, e: Edit, blurred: Boolean, w: Int, h: Int,
    ): Decoded? {
        val key = listOf(m, w, h, e.zoomPct, e.panX, e.panY, blurred)
        val d = kept.values.firstOrNull { it.key == key } ?: Decoded(
            key,
            images.load(m, w, h) { iw, ih -> visibleSourceRect(iw, ih, w, h, e.zoomPct, e.panX, e.panY, blurred) }
                ?: return null,
        )
        kept[slot] = d
        return d
    }

    private suspend fun frame(d: Decoded, e: Edit, px: Int, w: Int, h: Int): RenderFrame {
        val src = d.bitmap
        val bitmap = if (px == 0) src else {
            // blurSigmaPx da píxeles de la superficie, y el bitmap (la región visible) se ve ampliado `cover` veces:
            // ≈ 1, y más solo si la foto es más pequeña que la pantalla.
            val cover = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            withContext(Dispatchers.Default) { blur.blurred(d.key, src, blurSigmaPx(px, w) / cover) }
        }
        return RenderFrame(bitmap, WHOLE, e.filter.steps(), e.dimPct / 100f)
    }

    private companion object {
        /** El bitmap ya es la parte visible: se dibuja entero. */
        val WHOLE = SrcRect(0f, 0f, 1f, 1f)
    }
}
