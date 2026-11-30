package com.papercliff.sonda

import android.content.Context

enum class ColorsMode { AL_MOMENTO, AL_APAGAR }

/** Interruptores de los experimentos, compartidos entre la actividad de control y el fondo. */
object SondaPrefs {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("sonda", Context.MODE_PRIVATE)

    fun planB(c: Context): Boolean = prefs(c).getBoolean("planB", false)

    fun setPlanB(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("planB", on).apply()
    }

    fun colorsMode(c: Context): ColorsMode =
        runCatching { ColorsMode.valueOf(prefs(c).getString("colorsMode", null) ?: ColorsMode.AL_APAGAR.name) }
            .getOrDefault(ColorsMode.AL_APAGAR)

    fun setColorsMode(c: Context, m: ColorsMode) {
        prefs(c).edit().putString("colorsMode", m.name).apply()
    }
}
