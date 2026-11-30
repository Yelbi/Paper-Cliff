package com.papercliff.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.papercliff.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class LockScreenMode(val label: String) {
    AUTO("Automática"), ANIMATED("Animada"), STATIC("Foto fija")
}

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val masterDoubleTap: Boolean = true,
    val masterScreenOffOnly: Boolean = true,
    val lowBatteryPause: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    val lockScreenMode: LockScreenMode = LockScreenMode.AUTO,
    val paused: Boolean = false,
    val pausedRemainingSec: Int = -1,
    val onboardingDone: Boolean = false,
)

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    private object K {
        val theme = stringPreferencesKey("theme_mode")
        val doubleTap = booleanPreferencesKey("master_double_tap")
        val screenOff = booleanPreferencesKey("master_screen_off_only")
        val lowBattery = booleanPreferencesKey("low_battery_pause")
        val threshold = intPreferencesKey("low_battery_threshold")
        val lockMode = stringPreferencesKey("lock_screen_mode")
        val paused = booleanPreferencesKey("paused")
        val remaining = intPreferencesKey("paused_remaining_sec")
        val onboarding = booleanPreferencesKey("onboarding_done")
    }

    val settings: Flow<Settings> = dataStore.data.map { it.toSettings() }

    suspend fun update(f: (Settings) -> Settings) {
        dataStore.edit { p ->
            val s = f(p.toSettings())
            p[K.theme] = s.themeMode.name
            p[K.doubleTap] = s.masterDoubleTap
            p[K.screenOff] = s.masterScreenOffOnly
            p[K.lowBattery] = s.lowBatteryPause
            p[K.threshold] = s.lowBatteryThreshold
            p[K.lockMode] = s.lockScreenMode.name
            p[K.paused] = s.paused
            p[K.remaining] = s.pausedRemainingSec
            p[K.onboarding] = s.onboardingDone
        }
    }

    private fun Preferences.toSettings(): Settings {
        val d = Settings()
        return Settings(
            themeMode = this[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
            masterDoubleTap = this[K.doubleTap] ?: d.masterDoubleTap,
            masterScreenOffOnly = this[K.screenOff] ?: d.masterScreenOffOnly,
            lowBatteryPause = this[K.lowBattery] ?: d.lowBatteryPause,
            lowBatteryThreshold = this[K.threshold] ?: d.lowBatteryThreshold,
            lockScreenMode = this[K.lockMode]?.let { runCatching { LockScreenMode.valueOf(it) }.getOrNull() } ?: d.lockScreenMode,
            paused = this[K.paused] ?: d.paused,
            pausedRemainingSec = this[K.remaining] ?: d.pausedRemainingSec,
            onboardingDone = this[K.onboarding] ?: d.onboardingDone,
        )
    }
}
