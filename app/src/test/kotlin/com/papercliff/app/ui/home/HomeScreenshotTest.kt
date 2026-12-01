package com.papercliff.app.ui.home

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.testing.DemoState
import com.papercliff.app.testing.demoPainter
import com.papercliff.app.testing.matches
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.nav.BottomBar
import com.papercliff.app.ui.nav.Route
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h892dp-xhdpi")
class HomeScreenshotTest {
    @get:Rule val compose = createComposeRule()

    // 0,6 %: la cifra que enseña el prototipo (la real llega con la Tarea 18).
    private fun demoUi(target: Screen) = buildHomeUi(
        DemoState.inputs(target), emptyMap(), DemoState.now, ApplicationProvider.getApplicationContext<Context>().resources, batteryPct = 0.6,
    )

    private fun matches(name: String, target: Screen) = compose.matches(name) {
        CompositionLocalProvider(LocalMediaPainter provides demoPainter) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { HomeScreen(demoUi(target)) }
                BottomBar(Route.Home) {}
            }
        }
    }

    @Test fun inicio_bloqueo_claro() = matches("inicio-bloqueo-claro", LOCK)
    @Test fun inicio_bloqueo_oscuro() = matches("inicio-bloqueo-oscuro", LOCK)
    @Test fun inicio_inicio_claro() = matches("inicio-inicio-claro", HOME)
    @Test fun inicio_inicio_oscuro() = matches("inicio-inicio-oscuro", HOME)
}
