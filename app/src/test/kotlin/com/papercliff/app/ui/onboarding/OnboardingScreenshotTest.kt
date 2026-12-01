package com.papercliff.app.ui.onboarding

import android.content.Context
import android.content.pm.PackageManager.FEATURE_LIVE_WALLPAPER
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.testing.matches
import com.papercliff.app.ui.PaperCliffRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h892dp-xhdpi")
class OnboardingScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val res get() = ApplicationProvider.getApplicationContext<Context>().resources
    private fun nothingGranted() = OnboardingViewModel(res).perms.value

    private fun welcome(n: String) = compose.matches(n) { WelcomeScreen(phase = 0, onStart = {}) }
    private fun perms(n: String) = compose.matches(n) { PermsContent(nothingGranted(), onRow = {}, onBack = {}, onContinue = {}) }
    private fun start(n: String) = compose.matches(n) { StartScreen(onBack = {}, onPhotos = {}, onSkip = {}) }

    @Test fun bienvenida_claro() = welcome("bienvenida-claro")
    @Test fun bienvenida_oscuro() = welcome("bienvenida-oscuro")
    @Test fun permisos_claro() = perms("permisos-claro")
    @Test fun permisos_oscuro() = perms("permisos-oscuro")
    @Test fun primerPaso_claro() = start("primer-paso-claro")
    @Test fun primerPaso_oscuro() = start("primer-paso-oscuro")

    @Test fun incompatible_whenNoFeature() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(ctx.packageManager).setSystemFeature(FEATURE_LIVE_WALLPAPER, false)
        compose.setContent { PaperCliffRoot() }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Este teléfono no admite fondos animados").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Este teléfono no admite fondos animados").assertExists()
    }
}
