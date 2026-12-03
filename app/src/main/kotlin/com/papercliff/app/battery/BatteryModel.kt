package com.papercliff.app.battery

import kotlin.math.roundToInt

/** Estimación de la batería que gasta el fondo, a partir de la CPU del proceso. */
object BatteryModel {
    // Medidos en el POCO (docs/superpowers/fase0-resultados.md §8), con 4 cifras significativas.
    const val K_PCT_PER_CPU_SECOND = 0.0009168
    const val P_PCT_PER_SCREEN_MINUTE = 0.2091

    fun estimatePct(cpuMs: Long): Double = cpuMs / 1000.0 * K_PCT_PER_CPU_SECOND

    /** Minutos de pantalla encendida que gastan lo mismo que [pct]. */
    fun screenMinutes(pct: Double): Int = (pct / P_PCT_PER_SCREEN_MINUTE).roundToInt()

    /** La cifra única de batería: la de Ajustes y la línea de Inicio. */
    fun dayPct(hours: List<HourUsage>): Double = hours.sumOf { estimatePct(it.cpuMs) }
}
