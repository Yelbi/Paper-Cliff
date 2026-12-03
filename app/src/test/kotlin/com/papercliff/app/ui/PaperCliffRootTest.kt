package com.papercliff.app.ui

import android.content.Context
import android.content.pm.PackageManager.FEATURE_LIVE_WALLPAPER
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.testing.demoPainter
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.preview.LocalPreviewSurface
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class PaperCliffRootTest {
    @get:Rule val compose = createComposeRule()

    // Robolectric no trae activada la función de fondos animados.
    @Before fun liveWallpaperSupported() {
        shadowOf(ApplicationProvider.getApplicationContext<Context>().packageManager).setSystemFeature(FEATURE_LIVE_WALLPAPER, true)
    }

    private fun waitForText(text: String) =
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /** Compartir otra foto con la vista previa de una abierta enseña la nueva: cada ruta tiene su propio modelo. */
    @Test fun importWhilePreviewOpen_showsNewPhoto() {
        val imports = Channel<List<MediaKey>>(Channel.UNLIMITED)
        compose.setContent {
            // La superficie GL no existe en la JVM: aquí escribe la clave de la foto que dibujaría.
            CompositionLocalProvider(LocalMediaPainter provides demoPainter, LocalPreviewSurface provides { spec, m -> BasicText(spec.media.value, m) }) {
                PaperCliffRoot(imports.receiveAsFlow())
            }
        }
        imports.trySend(listOf(MediaKey("demo:1045")))
        waitForText("demo:1045")
        imports.trySend(listOf(MediaKey("demo:1050")))
        waitForText("demo:1050")
        compose.onNodeWithText("demo:1045").assertDoesNotExist()
    }
}
