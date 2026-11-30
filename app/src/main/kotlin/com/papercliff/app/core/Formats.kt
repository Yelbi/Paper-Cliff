package com.papercliff.app.core

import com.papercliff.app.domain.Order
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

private val DAYS = arrayOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
private val MONTHS = arrayOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)
private val MONTHS_SHORT = arrayOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

fun intervalLabel(min: Int): String = when {
    min < 60 -> "$min min"
    min < 1440 -> "${min / 60} h"
    else -> "${min / 1440} ${if (min / 1440 == 1) "día" else "días"}"
}

fun intervalBig(min: Int): Pair<String, String> = when {
    min < 60 -> min.toString() to if (min == 1) "minuto" else "minutos"
    min < 1440 -> (min / 60).let { it.toString() to if (it == 1) "hora" else "horas" }
    else -> (min / 1440).let { it.toString() to if (it == 1) "día" else "días" }
}

fun countdownLabel(seconds: Double): String {
    val total = max(0.0, ceil(seconds)).toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    fun p(n: Long) = n.toString().padStart(2, '0')
    return if (h > 0) "$h:${p(m)}:${p(s)}" else "${p(m)}:${p(s)}"
}

fun decimalEs(x: Double, digits: Int = 1): String {
    var scale = 1L
    repeat(digits) { scale *= 10 }
    val scaled = (abs(x) * scale).roundToLong()
    val int = scaled / scale
    val frac = scaled % scale
    val sign = if (x < 0 && scaled != 0L) "-" else ""
    return if (digits == 0) "$sign$int" else "$sign$int,${frac.toString().padStart(digits, '0')}"
}

fun percentEs(x: Double): String = "${decimalEs(x)} %"

fun thousandsEs(n: Int): String {
    val s = abs(n.toLong()).toString()
    val grouped = s.reversed().chunked(3).joinToString(".").reversed()
    return if (n < 0) "-$grouped" else grouped
}

fun fondos(n: Int): String = if (n == 1) "1 fondo" else "$n fondos"

fun rhythmLine(min: Int, order: Order): String = "Cada ${intervalLabel(min)} · ${order.label.lowercase()}"

fun carouselMeta(count: Int, min: Int, order: Order): String =
    "${fondos(count)} · cada ${intervalLabel(min)} · ${order.label.lowercase()}"

fun positionLabel(index: Int, total: Int): String =
    "${(index + 1).toString().padStart(2, '0')} / ${total.toString().padStart(2, '0')}"

private fun dayName(d: LocalDate) = DAYS[d.dayOfWeek.value - 1]

fun lockDateShort(d: LocalDate): String = "${dayName(d)}, ${d.dayOfMonth} ${MONTHS_SHORT[d.monthValue - 1]}"

fun lockDateLong(d: LocalDate): String = "${dayName(d)}, ${d.dayOfMonth} de ${MONTHS[d.monthValue - 1]}"

fun clockLabel(t: LocalTime): String = "${t.hour}:${t.minute.toString().padStart(2, '0')}"
