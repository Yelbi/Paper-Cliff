package com.papercliff.app.render

import com.papercliff.app.domain.FilterName
import kotlin.math.cos
import kotlin.math.sin

/**
 * Funciones de filtro de CSS como matrices de color de 4x5 (filas R, G, B, A; la quinta columna es el
 * desplazamiento en unidades de 0 a 1), con las fórmulas de la especificación W3C Filter Effects.
 */
sealed interface CssFn {
    fun matrix(): FloatArray

    data class Sepia(val a: Float) : CssFn {
        override fun matrix(): FloatArray {
            val s = 1f - a.coerceIn(0f, 1f)
            return rows(
                0.393f + 0.607f * s, 0.769f - 0.769f * s, 0.189f - 0.189f * s, 0f,
                0.349f - 0.349f * s, 0.686f + 0.314f * s, 0.168f - 0.168f * s, 0f,
                0.272f - 0.272f * s, 0.534f - 0.534f * s, 0.131f + 0.869f * s, 0f,
            )
        }
    }

    data class Saturate(val a: Float) : CssFn {
        override fun matrix(): FloatArray = rows(
            0.213f + 0.787f * a, 0.715f - 0.715f * a, 0.072f - 0.072f * a, 0f,
            0.213f - 0.213f * a, 0.715f + 0.285f * a, 0.072f - 0.072f * a, 0f,
            0.213f - 0.213f * a, 0.715f - 0.715f * a, 0.072f + 0.928f * a, 0f,
        )
    }

    data class HueRotate(val deg: Float) : CssFn {
        override fun matrix(): FloatArray {
            val r = Math.toRadians(deg.toDouble())
            val c = cos(r).toFloat()
            val s = sin(r).toFloat()
            return rows(
                0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f,
                0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f,
                0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f,
            )
        }
    }

    data class Brightness(val a: Float) : CssFn {
        override fun matrix(): FloatArray = rows(
            a, 0f, 0f, 0f,
            0f, a, 0f, 0f,
            0f, 0f, a, 0f,
        )
    }

    data class Contrast(val a: Float) : CssFn {
        override fun matrix(): FloatArray = rows(
            a, 0f, 0f, 0.5f * (1f - a),
            0f, a, 0f, 0.5f * (1f - a),
            0f, 0f, a, 0.5f * (1f - a),
        )
    }

    data class Grayscale(val a: Float) : CssFn {
        override fun matrix(): FloatArray {
            val s = 1f - a.coerceIn(0f, 1f)
            return rows(
                0.2126f + 0.7874f * s, 0.7152f - 0.7152f * s, 0.0722f - 0.0722f * s, 0f,
                0.2126f - 0.2126f * s, 0.7152f + 0.2848f * s, 0.0722f - 0.0722f * s, 0f,
                0.2126f - 0.2126f * s, 0.7152f - 0.7152f * s, 0.0722f + 0.9278f * s, 0f,
            )
        }
    }
}

/** Arma una matriz de 4x5 (20 valores) a partir de las tres filas de color: cada fila es r, g, b y desplazamiento. */
private fun rows(vararg v: Float): FloatArray {
    require(v.size == 12)
    val m = FloatArray(20)
    for (row in 0 until 3) for (col in 0 until 4) m[row * 5 + (if (col < 3) col else 4)] = v[row * 4 + col]
    m[18] = 1f // la fila del alfa deja el alfa igual
    return m
}

private fun chain(vararg fns: CssFn): List<FloatArray> = fns.map { it.matrix() }

/** Una matriz por función, en el orden de la cadena CSS del filtro. Original no tiene pasos. */
fun FilterName.steps(): List<FloatArray> = when (this) {
    FilterName.ORIGINAL -> emptyList()
    FilterName.PAPEL -> chain(CssFn.Sepia(.22f), CssFn.Saturate(.85f), CssFn.Brightness(1.04f), CssFn.Contrast(.96f))
    FilterName.MONO -> chain(CssFn.Grayscale(1f), CssFn.Contrast(1.08f))
    FilterName.FRIO -> chain(CssFn.Saturate(.9f), CssFn.HueRotate(-12f), CssFn.Brightness(1.03f))
    FilterName.CALIDO -> chain(CssFn.Sepia(.3f), CssFn.Saturate(1.25f), CssFn.HueRotate(-8f))
    FilterName.NOCHE -> chain(CssFn.Brightness(.68f), CssFn.Contrast(1.12f), CssFn.Saturate(.75f))
}

/** Aplica los pasos a un color (valores de 0 a 1), recortando a [0,1] después de cada paso, como el navegador. */
fun applySteps(rgb: FloatArray, steps: List<FloatArray>): FloatArray {
    var r = rgb[0]
    var g = rgb[1]
    var b = rgb[2]
    for (m in steps) {
        val nr = (m[0] * r + m[1] * g + m[2] * b + m[4]).coerceIn(0f, 1f)
        val ng = (m[5] * r + m[6] * g + m[7] * b + m[9]).coerceIn(0f, 1f)
        val nb = (m[10] * r + m[11] * g + m[12] * b + m[14]).coerceIn(0f, 1f)
        r = nr; g = ng; b = nb
    }
    return floatArrayOf(r, g, b)
}

/**
 * Producto de las matrices (el primer paso se aplica primero), con desplazamientos de 0 a 255,
 * para el `ColorMatrix` de Compose en las miniaturas. No recorta entre pasos: es una aproximación.
 */
fun composeForCompose(steps: List<FloatArray>): FloatArray {
    var acc = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    for (m in steps) acc = multiply(m, acc) // m se aplica después de acc
    for (row in 0 until 4) acc[row * 5 + 4] *= 255f
    return acc
}

/** a * b con ambas como matrices 5x5 homogéneas (la última fila es 0 0 0 0 1). */
private fun multiply(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (i in 0 until 4) for (j in 0 until 5) {
        var s = 0f
        for (k in 0 until 4) s += a[i * 5 + k] * b[k * 5 + j]
        if (j == 4) s += a[i * 5 + 4]
        out[i * 5 + j] = s
    }
    return out
}
