package com.papercliff.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException

/** Carga una foto para una superficie de [w]×[h]. Null si la foto ya no existe. */
fun interface ImageSource {
    suspend fun load(m: MediaKey, w: Int, h: Int): Bitmap?
}

/**
 * Decodifica fotos de la galería (`content://`) o importadas (`file://`) reduciéndolas con potencias de 2 hasta que su
 * lado corto quede entre el de la superficie y el doble. En sRGB, porque el renderizador no gestiona espacios de color
 * (una foto Display P3 se vería apagada), y en memoria normal, para poder leer sus píxeles (desenfoque, colores del
 * sistema y foto fija del bloqueo).
 *
 * Una foto borrada (`FileNotFoundException`) da null. Sin permiso, la `SecurityException` sale: el motor publica
 * `NO_PERMISSION` y nunca quita fotos de un carrusel por eso (ruling de la Tarea 9).
 */
class BitmapLoader(context: Context) : ImageSource {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun load(m: MediaKey, w: Int, h: Int): Bitmap? = withContext(Dispatchers.IO) {
        val target = minOf(w, h).coerceAtLeast(1)
        try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, Uri.parse(m.value))) { decoder, info, _ ->
                var sample = 1
                while (minOf(info.size.width, info.size.height) / (sample * 2) >= target) sample *= 2
                decoder.setTargetSampleSize(sample)
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (e: FileNotFoundException) {
            null
        }
    }
}
