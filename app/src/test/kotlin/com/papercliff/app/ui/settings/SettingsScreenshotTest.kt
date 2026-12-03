package com.papercliff.app.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.data.LockScreenMode
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.testing.demoPainter
import com.papercliff.app.testing.matches
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.nav.BottomBar
import com.papercliff.app.ui.nav.Route
import com.papercliff.app.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** El estado del prototipo: barras de demostración, 0,6 %, ahorro activo y Costa al amanecer en el widget. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h892dp-xhdpi")
class SettingsScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val demo = listOf(5, 6, 4, 3, 5, 7, 6, 8, 9, 7, 5, 3, 2, 1, 1, 1, 1, 1, 2, 4, 6, 7, 8, 5)
    private val ui = SettingsUi(
        dayPct = "≈ 0,6 %", saver = true, screenLine = "Como 4 min de pantalla.",
        bars = demo.mapIndexed { i, v -> Bar(6 + v * 5, i == 23) },
        hourLabels = listOf("10:00", "16:00", "22:00", "04:00", "Ahora"),
        lowOn = true, lowDesc = "Por debajo del 20 %", threshold = 20, screenOffOnly = true,
        lockMode = LockScreenMode.AUTO, lockModeDesc = "Paper Cliff elige según tu teléfono", doubleTap = true, theme = ThemeMode.SYSTEM,
        perms = listOf(PermStatus("Fotos y videos", "Permitido", true), PermStatus("Fondo animado", "Activo", true), PermStatus("Notificaciones", "Permitidas", true)),
        widgetCarousel = "Costa al amanecer", widgetImage = MediaKey("demo:1049"), countdown = "07:42",
    )

    private fun matches(name: String) = compose.matches(name) {
        CompositionLocalProvider(LocalMediaPainter provides demoPainter) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { SettingsScreen(ui) }
                BottomBar(Route.Settings) {}
            }
        }
    }

    @Test fun ajustes_claro() = matches("ajustes-claro")
    @Test fun ajustes_oscuro() = matches("ajustes-oscuro")
}
