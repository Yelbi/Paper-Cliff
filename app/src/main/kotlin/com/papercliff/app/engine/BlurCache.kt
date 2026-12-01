package com.papercliff.app.engine

import android.graphics.Bitmap
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.render.gaussianBlur

/**
 * Versiones desenfocadas de las fotos, para que dibujar no cueste nada. `gaussianBlur` es O(ancho·alto·radio) y no
 * tiene tope, así que trabaja a 1/4 de tamaño con `sigma/4`: el renderizador la estira, y desenfocada no se nota.
 * Guarda las 2 últimas (LRU). Un solo hilo a la vez: `FrameSource` la usa dentro de un motor, de una en una.
 */
class BlurCache {
    private val cache = object : LinkedHashMap<Pair<MediaKey, Float>, Bitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<MediaKey, Float>, Bitmap>) = size > 2
    }

    /** [src] desenfocada con [sigmaPx] (en píxeles de [src]). */
    fun blurred(m: MediaKey, src: Bitmap, sigmaPx: Float): Bitmap = cache.getOrPut(m to sigmaPx) {
        val w = (src.width / 4).coerceAtLeast(1)
        val h = (src.height / 4).coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
        Bitmap.createBitmap(gaussianBlur(px, w, h, sigmaPx / 4), w, h, Bitmap.Config.ARGB_8888)
    }
}
