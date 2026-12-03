package com.papercliff.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.clockLabel
import com.papercliff.app.core.countdownLabel
import com.papercliff.app.core.lockDateLong
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.testing.DemoState
import com.papercliff.app.testing.demoPainter
import com.papercliff.app.testing.matches
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.home.EditedImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneId

/** El estado del prototipo al abrir la vista previa de la foto 1045 desde Inicio, con Aplicar abierto en la última. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h892dp-xhdpi")
class PreviewScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val ui = PreviewUi(
        media = MediaKey("demo:1045"), mode = Screen.LOCK, tool = PreviewTool.FILTERS, edit = Edit(), sheetOpen = true,
        applyOpen = false, applyTarget = ApplyTarget.BOTH, keep = true, keepEnabled = true,
        keepLabel = "Añadir también a «Costa al amanecer»", frameHint = "Amplía y arrastra la imagen para encuadrar.",
    )
    private val at = Instant.ofEpochMilli(DemoState.now).atZone(ZoneId.systemDefault())
    private val mock = PreviewMock(lockDateLong(at.toLocalDate()), clockLabel(at.toLocalTime()), "Costa al amanecer", countdownLabel(462.0))

    /** En la JVM no hay GL: la foto se dibuja con Compose, el filtro como `ColorMatrix` y el atenuado encima. */
    private val imageSurface: @Composable (PreviewSpec, Modifier) -> Unit = { spec, modifier ->
        Box(modifier) {
            EditedImage(spec.media, spec.edit)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = spec.edit.dimPct / 100f)))
        }
    }

    // La vista previa llega hasta arriba, detrás de la barra de estado, como en las capturas.
    private fun matches(name: String, u: PreviewUi) = compose.matches(name, top = 0.dp) {
        CompositionLocalProvider(LocalMediaPainter provides demoPainter, LocalPreviewSurface provides imageSurface) { PreviewScreen(u, mock) }
    }

    @Test fun vista_previa_bloqueo_claro() = matches("vista-previa-bloqueo-claro", ui)
    @Test fun vista_previa_bloqueo_oscuro() = matches("vista-previa-bloqueo-oscuro", ui)
    @Test fun vista_previa_inicio_claro() = matches("vista-previa-inicio-claro", ui.copy(mode = Screen.HOME))
    @Test fun vista_previa_inicio_oscuro() = matches("vista-previa-inicio-oscuro", ui.copy(mode = Screen.HOME))
    @Test fun aplicar_claro() = matches("aplicar-claro", ui.copy(mode = Screen.HOME, applyOpen = true))
    @Test fun aplicar_oscuro() = matches("aplicar-oscuro", ui.copy(mode = Screen.HOME, applyOpen = true))
}
