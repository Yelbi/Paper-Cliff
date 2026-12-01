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
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
 * `NO_PERMISSION` y nunca quita fotos de un carrusel por eso (ruling de la Tarea 9). Una foto dañada o sin memoria para
 * decodificarla lanza `IOException`: el motor se queda con lo que se ve.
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
                    val (tw, th) = decodeSize(iw, ih, r, w, h)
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
            } catch (e: OutOfMemoryError) {
                // Como una foto dañada: el motor se queda con lo que se ve y no la quita del carrusel.
                throw IOException("Sin memoria para decodificar ${m.value}", e)
            }
        }
}

/** El intermedio del códec (la foto entera, muestreada) no pasa de 24 MP. */
private const val MAX_DECODE_PX = 24_000_000.0

/**
 * Tamaño al que se escala la foto entera para que su parte visible [region] cubra la superficie de [w]×[h], sin
 * ampliarla. Antes de escalar, el códec decodifica la foto entera con un paso entero que saca de este tamaño: por
 * encima de 24 MP el factor se limita a 1/ceil(√(píxeles / 24 MP)), así que ese paso deja el intermedio en 24 MP como
 * mucho. Si con ese límite la región ya no cubre la superficie (una panorámica, o una apaisada de 25 a 45 MP en una
 * pantalla vertical), se verá algo ampliada.
 */
internal fun decodeSize(imageW: Int, imageH: Int, region: SrcRect, w: Int, h: Int): Pair<Int, Int> {
    val f = minOf(1f, maxOf(w / ((region.right - region.left) * imageW), h / ((region.bottom - region.top) * imageH)))
    val step = ceil(sqrt(imageW.toDouble() * imageH / MAX_DECODE_PX)).toInt().coerceAtLeast(1)
    // División entera: así el paso del códec (foto ÷ tamaño, también entera) no baja de `step` al redondear.
    return minOf((imageW * f).roundToInt(), imageW / step) to minOf((imageH * f).roundToInt(), imageH / step)
}
