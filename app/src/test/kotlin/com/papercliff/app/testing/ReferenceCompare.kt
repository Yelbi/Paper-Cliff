package com.papercliff.app.testing

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/** Comparador de capturas con tolerancia de color y de desplazamiento, para las pruebas contra el prototipo. */
object ReferenceCompare {

    /**
     * Fracción de píxeles distintos entre [actual] y [expected], sin contar las franjas [ignoreTopPx] (barra de
     * estado) y [ignoreBottomPx] (barra de gestos). Un píxel es distinto si **ningún** píxel a [radius] de
     * distancia en la otra imagen está dentro de [channelTolerance] en los cuatro canales (ARGB). Se mira en
     * los dos sentidos, de modo que un elemento que falta o que sobra también cuenta.
     */
    fun diffRatio(
        actual: BufferedImage,
        expected: BufferedImage,
        channelTolerance: Int = 32,
        radius: Int = 2,
        ignoreTopPx: Int = 72,
        ignoreBottomPx: Int = 24,
    ): Double {
        val diff = diffMask(actual, expected, channelTolerance, radius, ignoreTopPx, ignoreBottomPx)
        val counted = diff.width * maxOf(0, diff.height - ignoreTopPx - ignoreBottomPx)
        if (counted == 0) return 0.0
        return diff.count / counted.toDouble()
    }

    /** Falla si la diferencia supera [maxDiffRatio]; escribe en [diffOut] la imagen de diferencias. */
    fun assertMatches(
        actual: File,
        expected: File,
        maxDiffRatio: Double = 0.04,
        diffOut: File,
    ) {
        val a = ImageIO.read(actual) ?: throw IllegalArgumentException("${actual.name}: no es una imagen")
        val e = ImageIO.read(expected) ?: throw IllegalArgumentException("${expected.name}: no es una imagen")
        val mask = diffMask(a, e, 32, 2, 72, 24)
        val counted = mask.width * maxOf(0, mask.height - 72 - 24)
        val ratio = if (counted == 0) 0.0 else mask.count / counted.toDouble()
        diffOut.absoluteFile.parentFile?.mkdirs()
        ImageIO.write(diffImage(e, mask), "png", diffOut)
        if (ratio > maxDiffRatio) throw AssertionError("${actual.name}: $ratio > $maxDiffRatio")
    }

    private class Mask(val width: Int, val height: Int, val bits: BooleanArray, val count: Int)

    private fun diffMask(
        actual: BufferedImage,
        expected: BufferedImage,
        tol: Int,
        radius: Int,
        top: Int,
        bottom: Int,
    ): Mask {
        require(actual.width == expected.width && actual.height == expected.height) {
            "Tamaños distintos: ${actual.width}x${actual.height} frente a ${expected.width}x${expected.height}"
        }
        val w = actual.width
        val h = actual.height
        val a = IntArray(w * h).also { actual.getRGB(0, 0, w, h, it, 0, w) }
        val e = IntArray(w * h).also { expected.getRGB(0, 0, w, h, it, 0, w) }
        val bits = BooleanArray(w * h)
        var count = 0
        for (y in top until h - bottom) for (x in 0 until w) {
            val i = y * w + x
            if (!hasNear(a[i], e, w, h, x, y, radius, tol) || !hasNear(e[i], a, w, h, x, y, radius, tol)) {
                bits[i] = true
                count++
            }
        }
        return Mask(w, h, bits, count)
    }

    private fun hasNear(px: Int, other: IntArray, w: Int, h: Int, x: Int, y: Int, radius: Int, tol: Int): Boolean {
        for (yy in maxOf(0, y - radius)..minOf(h - 1, y + radius)) for (xx in maxOf(0, x - radius)..minOf(w - 1, x + radius)) {
            if (close(px, other[yy * w + xx], tol)) return true
        }
        return false
    }

    private fun close(p: Int, q: Int, tol: Int): Boolean =
        abs((p ushr 24) - (q ushr 24)) <= tol &&
            abs(((p shr 16) and 0xFF) - ((q shr 16) and 0xFF)) <= tol &&
            abs(((p shr 8) and 0xFF) - ((q shr 8) and 0xFF)) <= tol &&
            abs((p and 0xFF) - (q and 0xFF)) <= tol

    /** La referencia aclarada, con los píxeles distintos en magenta. */
    private fun diffImage(reference: BufferedImage, mask: Mask): BufferedImage {
        val out = BufferedImage(mask.width, mask.height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until mask.height) for (x in 0 until mask.width) {
            out.setRGB(
                x, y,
                if (mask.bits[y * mask.width + x]) 0xFFFF00FF.toInt() else lighten(reference.getRGB(x, y)),
            )
        }
        return out
    }

    private fun lighten(p: Int): Int {
        fun ch(shift: Int) = (((p shr shift) and 0xFF) * 0.35 + 255 * 0.65).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
