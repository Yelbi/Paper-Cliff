package com.papercliff.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

val LocalPcColors = staticCompositionLocalOf { LightPcColors }

object Pc {
    val colors: PcColors
        @Composable @ReadOnlyComposable get() = LocalPcColors.current
}

@Composable
fun PaperCliffTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(
        LocalPcColors provides if (dark) DarkPcColors else LightPcColors,
        content = content,
    )
}
