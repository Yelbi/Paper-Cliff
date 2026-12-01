package com.papercliff.app.engine

import android.view.MotionEvent
import kotlin.math.hypot

/**
 * Doble toque a partir de los sucesos táctiles crudos. Un toque es DOWN→UP de `≤ maxTapMs` que no se mueve más de
 * `slopPx`; hay doble toque si el UP del segundo llega `≤ timeoutMs` tras el del primero y su DOWN está a `≤ slopPx`.
 * Las constantes de MotionEvent se insertan como enteros: se prueba en la JVM.
 */
class DoubleTapDetector(private val slopPx: Float, private val timeoutMs: Long = 300, private val maxTapMs: Long = 250) {
    private var downT = 0L
    private var downX = 0f
    private var downY = 0f
    private var tapping = false   // hay un DOWN y aún no se ha movido más de slopPx
    private var firstUpT: Long? = null
    private var firstX = 0f
    private var firstY = 0f

    private fun near(ax: Float, ay: Float, bx: Float, by: Float) = hypot(ax - bx, ay - by) <= slopPx

    fun onTouch(action: Int, x: Float, y: Float, t: Long): Boolean {
        when (action) {
            MotionEvent.ACTION_DOWN -> { downT = t; downX = x; downY = y; tapping = true }
            MotionEvent.ACTION_MOVE -> if (!near(x, y, downX, downY)) tapping = false
            MotionEvent.ACTION_UP -> {
                val tap = tapping && near(x, y, downX, downY) && t - downT <= maxTapMs
                tapping = false
                val first = firstUpT
                if (tap && first != null && t - first <= timeoutMs && near(downX, downY, firstX, firstY)) {
                    firstUpT = null   // el tercer toque empieza de cero
                    return true
                }
                if (tap) { firstUpT = t; firstX = downX; firstY = downY } else firstUpT = null
            }
            MotionEvent.ACTION_CANCEL -> { tapping = false; firstUpT = null }
        }
        return false
    }
}
