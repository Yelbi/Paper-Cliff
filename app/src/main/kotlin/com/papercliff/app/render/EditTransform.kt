package com.papercliff.app.render

/** Región de la imagen, en coordenadas de 0 a 1. */
data class SrcRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Reproduce el CSS del prototipo: `object-fit: cover`, `transform: scale(s)` y
 * `transform-origin: panX% panY%`, con `s = zoom/100 × (blurred ? 1,06 : 1)`.
 * Devuelve la parte de la imagen que queda visible en la vista.
 */
fun visibleSourceRect(
    imageW: Int, imageH: Int, viewW: Int, viewH: Int,
    zoomPct: Int, panX: Float, panY: Float, blurred: Boolean,
): SrcRect {
    val s = zoomPct / 100f * (if (blurred) 1.06f else 1f)
    val cover = maxOf(viewW.toFloat() / imageW, viewH.toFloat() / imageH)
    val dispW = imageW * cover
    val dispH = imageH * cover
    val offX = (viewW - dispW) / 2f
    val offY = (viewH - dispH) / 2f

    val ox = panX / 100f * viewW
    val oy = panY / 100f * viewH
    val x0 = ox * (1f - 1f / s)
    val x1 = ox + (viewW - ox) / s
    val y0 = oy * (1f - 1f / s)
    val y1 = oy + (viewH - oy) / s

    return SrcRect(
        left = (x0 - offX) / dispW,
        top = (y0 - offY) / dispH,
        right = (x1 - offX) / dispW,
        bottom = (y1 - offY) / dispH,
    )
}
