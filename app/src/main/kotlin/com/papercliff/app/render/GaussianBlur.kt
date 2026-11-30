package com.papercliff.app.render

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

/** Desenfoque de CSS (px) a píxeles del dispositivo: `px × anchoSuperficie / 412`. */
fun blurSigmaPx(blurCssPx: Int, surfaceWidthPx: Int): Float = blurCssPx * surfaceWidthPx / 412f

/**
 * Desenfoque gaussiano separable sobre píxeles ARGB (todos los canales, alfa incluido),
 * con bordes repetidos y núcleo de radio ceil(3σ). `sigma <= 0` devuelve una copia idéntica.
 */
fun gaussianBlur(argb: IntArray, w: Int, h: Int, sigma: Float): IntArray {
    if (sigma <= 0f) return argb.copyOf()
    val radius = ceil(3f * sigma).toInt()
    val kernel = FloatArray(2 * radius + 1)
    var sum = 0f
    for (i in kernel.indices) {
        val d = (i - radius).toFloat()
        kernel[i] = exp(-d * d / (2f * sigma * sigma))
        sum += kernel[i]
    }
    for (i in kernel.indices) kernel[i] /= sum

    // Pasada horizontal a un búfer de floats (sin redondeos intermedios), luego la vertical.
    val tmp = FloatArray(w * h * 4)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            var a = 0f; var r = 0f; var g = 0f; var b = 0f
            for (k in -radius..radius) {
                val p = argb[row + (x + k).coerceIn(0, w - 1)]
                val wt = kernel[k + radius]
                a += wt * (p ushr 24); r += wt * ((p shr 16) and 0xFF)
                g += wt * ((p shr 8) and 0xFF); b += wt * (p and 0xFF)
            }
            val o = (row + x) * 4
            tmp[o] = a; tmp[o + 1] = r; tmp[o + 2] = g; tmp[o + 3] = b
        }
    }
    val out = IntArray(w * h)
    for (y in 0 until h) {
        for (x in 0 until w) {
            var a = 0f; var r = 0f; var g = 0f; var b = 0f
            for (k in -radius..radius) {
                val o = ((y + k).coerceIn(0, h - 1) * w + x) * 4
                val wt = kernel[k + radius]
                a += wt * tmp[o]; r += wt * tmp[o + 1]; g += wt * tmp[o + 2]; b += wt * tmp[o + 3]
            }
            out[y * w + x] = (a.toByte8() shl 24) or (r.toByte8() shl 16) or (g.toByte8() shl 8) or b.toByte8()
        }
    }
    return out
}

private fun Float.toByte8(): Int = roundToInt().coerceIn(0, 255)
