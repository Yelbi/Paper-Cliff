package com.papercliff.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.render.SrcRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import kotlin.math.roundToInt

/** Carga la parte visible de una foto para una superficie de [w]×[h]. Null si la foto ya no existe. */
fun interface ImageSource {
    /** [region] da la parte visible (de 0 a 1) según el tamaño de la foto, que solo se sabe al leer su cabecera. */
    suspend fun load(m: MediaKey, w: Int, h: Int, region: (imageW: Int, imageH: Int) -> SrcRect): Bitmap?
}

/**
 * Decodifica fotos de la galería (`content://`) o importadas (`file://`): solo la parte visible, reducida para que
 * cubra la superficie sin ampliarla (una foto más pequeña queda a su tamaño). Así una foto apaisada no se ve borrosa y
 * una de 50 MP no ocupa más que una pantalla. En sRGB, porque el renderizador no gestiona espacios de color (una foto
 * Display P3 se vería apagada), y en memoria normal, para poder leer sus píxeles (desenfoque, colores del sistema y
 * foto fija del bloqueo).
 *
 * Una foto borrada (`FileNotFoundException`) da null. Sin permiso, la `SecurityException` sale: el motor publica
 * `NO_PERMISSION` y nunca quita fotos de un carrusel por eso (ruling de la Tarea 9).
 */
class BitmapLoader(context: Context) : ImageSource {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun load(m: MediaKey, w: Int, h: Int, region: (imageW: Int, imageH: Int) -> SrcRect): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, Uri.parse(m.value))) { decoder, info, _ ->
                    val iw = info.size.width
                    val ih = info.size.height
                    val r = region(iw, ih)
                    // Escala con la que la región cubre la superficie, sin pasar de 1: nunca se amplía al decodificar.
                    val f = minOf(1f, maxOf(w / ((r.right - r.left) * iw), h / ((r.bottom - r.top) * ih)))
                    val tw = (iw * f).roundToInt()
                    val th = (ih * f).roundToInt()
                    val cw = ((r.right - r.left) * tw).roundToInt().coerceIn(1, tw)
                    val ch = ((r.bottom - r.top) * th).roundToInt().coerceIn(1, th)
                    val left = (r.left * tw).roundToInt().coerceIn(0, tw - cw)
                    val top = (r.top * th).roundToInt().coerceIn(0, th - ch)
                    decoder.setTargetSize(tw, th)
                    decoder.crop = Rect(left, top, left + cw, top + ch) // en la foto ya escalada
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } catch (e: FileNotFoundException) {
                null
            }
        }
}
