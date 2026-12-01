package com.papercliff.app.ui.create

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Target
import com.papercliff.app.media.Album
import com.papercliff.app.testing.DemoState
import com.papercliff.app.testing.demoPainter
import com.papercliff.app.testing.matches
import com.papercliff.app.ui.components.LocalMediaPainter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** El estado inicial del prototipo: álbum «Viajes» (18 fotos) con 8 seleccionadas. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h892dp-xhdpi")
class CreateScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun keys(vararg ids: Int) = ids.map { MediaKey("demo:$it") }
    private val viajes = AlbumRef.Bucket(1, "Viajes")
    private val grid = keys(1036, 1043, 1015, 1035, 1018, 1051, 1037, 17, 1011, 1009, 1006, 1039, 1047, 1065, 1026, 1029, 1061, 1044)

    private fun ui(step: Int) = CreateUi(
        step = step, editing = false,
        kicker = "Nuevo carrusel · $step de 3",
        title = listOf("Elige tus fondos", "Ritmo", "Dónde se ve")[step - 1],
        sub = listOf(
            "Fotos de tus álbumes. El orden en que las tocas es el orden del carrusel.",
            "Cada cuánto cambia y qué más lo dispara.",
            "Pantalla de bloqueo, de inicio o una distinta en cada una.",
        )[step - 1],
        albums = listOf(
            Album(viajes, "Viajes", 18, grid[0]), Album(AlbumRef.Favorites, "Favoritos", 12, grid[0]),
            Album(AlbumRef.Bucket(3, "Cámara"), "Cámara", 1204, grid[0]),
        ),
        album = viajes, wholeAlbum = false, grid = grid, selection = grid.take(8),
        rhythm = Rhythm(), target = Target.DISTINCT, name = "Viajes 2026", blurOnHome = false,
        summary = "8 fondos · cada 10 min · aleatorio",
        footNote = listOf("8 seleccionados", "Cada 10 min", "")[step - 1],
        nextLabel = if (step < 3) "Siguiente" else "Crear y aplicar", nextEnabled = true,
        homeCarouselName = "Calma",
    )

    private fun matches(name: String, step: Int) = compose.matches(name) {
        CompositionLocalProvider(LocalMediaPainter provides demoPainter) { CreateScreen(ui(step), homeCover = DemoState.carousels[1].items.first()) }
    }

    @Test fun crear_1_claro() = matches("crear-1-claro", 1)
    @Test fun crear_1_oscuro() = matches("crear-1-oscuro", 1)
    @Test fun crear_2_claro() = matches("crear-2-claro", 2)
    @Test fun crear_2_oscuro() = matches("crear-2-oscuro", 2)
    @Test fun crear_3_claro() = matches("crear-3-claro", 3)
    @Test fun crear_3_oscuro() = matches("crear-3-oscuro", 3)
}
