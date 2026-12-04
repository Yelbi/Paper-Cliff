package com.papercliff.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.papercliff.app.R
import com.papercliff.app.data.Settings
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.graph
import com.papercliff.app.ui.components.LocalToasts
import com.papercliff.app.ui.components.Placeholder
import com.papercliff.app.ui.components.ToastHost
import com.papercliff.app.ui.components.ToastState
import com.papercliff.app.ui.create.CreateRoute
import com.papercliff.app.ui.home.HomeRoute
import com.papercliff.app.ui.nav.AppNavigator
import com.papercliff.app.ui.nav.BottomBar
import com.papercliff.app.ui.nav.Route
import com.papercliff.app.ui.nav.TabRoutes
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.ui.onboarding.IncompatibleScreen
import com.papercliff.app.ui.onboarding.OnboardingViewModel
import com.papercliff.app.ui.onboarding.PermsScreen
import com.papercliff.app.ui.onboarding.StartScreen
import com.papercliff.app.ui.onboarding.WelcomeRoute
import com.papercliff.app.ui.preview.PreviewRoute
import com.papercliff.app.ui.settings.CreditsScreen
import com.papercliff.app.ui.settings.SettingsRoute
import com.papercliff.app.ui.theme.PaperCliffTheme
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Conserva el navegador al rotar o cambiar el tema; tras la muerte del proceso se vuelve a la ruta inicial. */
private class NavViewModel(start: Route) : ViewModel() {
    val nav = AppNavigator(start)
}

/** [imports]: fotos compartidas desde otras apps; una abre la vista previa y varias, Crear. */
@Composable
fun PaperCliffRoot(imports: Flow<List<MediaKey>> = emptyFlow()) {
    val context = LocalContext.current
    val settings by remember { context.graph().settings.settings }.collectAsState(initial = null)
    PaperCliffTheme(settings?.themeMode ?: ThemeMode.SYSTEM) {
        Box(Modifier.fillMaxSize().background(Pc.colors.bg)) {
            // Hasta leer los ajustes no se sabe si falta la bienvenida: se muestra el nombre, como pantalla de carga.
            val s = settings
            if (s == null) Box(Modifier.statusBarsPadding()) { Placeholder(stringResource(R.string.app_name)) }
            else Shell(s, imports, onExit = { (context as? Activity)?.finish() })
        }
    }
}

@Composable
private fun Shell(settings: Settings, imports: Flow<List<MediaKey>>, onExit: () -> Unit) {
    val context = LocalContext.current
    val start = when {
        !LiveWallpaper.isSupported(context.packageManager) -> Route.Incompatible
        settings.onboardingDone -> Route.Home
        else -> Route.Welcome
    }
    val nav = viewModel<NavViewModel>(factory = viewModelFactory { initializer { NavViewModel(start) } }).nav
    val onboarding = viewModel<OnboardingViewModel>(factory = viewModelFactory {
        initializer {
            // La lambda vive en el ViewModel, que sobrevive a la actividad: nada de capturarla.
            val app = context.applicationContext
            OnboardingViewModel(app.resources) { app.graph().settings.update { it.copy(onboardingDone = true) } }
        }
    })
    val stack by nav.stack.collectAsState()
    val route = stack.last()
    BackHandler { if (!nav.back()) onExit() }
    LaunchedEffect(nav) {
        imports.collect { keys ->
            if (start != Route.Incompatible) nav.go(if (keys.size == 1) Route.Preview(keys.single(), Route.Home) else Route.Create(preselected = keys))
        }
    }
    val toasts = remember { ToastState() }
    LaunchedEffect(onboarding) { onboarding.toasts.collect { toasts.show(it) } }
    CompositionLocalProvider(LocalToasts provides toasts) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                // La vista previa ocupa toda la pantalla, como el fondo real: ella misma deja sitio a la barra de estado.
                Box(Modifier.weight(1f).then(if (route is Route.Preview) Modifier else Modifier.statusBarsPadding())) {
                    // Tareas 15-18 sustituyen estos marcadores por las pantallas reales. Cada ruta es su propia composición:
                    // de Preview(A) a Preview(B) (o de un Crear a otro) no se reutiliza el estado ni el modelo de la anterior.
                    key(route) { when (route) {
                        Route.Welcome -> WelcomeRoute(onStart = { nav.go(Route.Perms) })
                        Route.Perms -> PermsScreen(onboarding, onBack = { nav.back() }, onContinue = { nav.go(Route.Start) })
                        Route.Start -> StartScreen(
                            onBack = { nav.back() },
                            onPhotos = { onboarding.finish { nav.replaceAll(Route.Home); nav.go(Route.Create()) } },
                            onSkip = { onboarding.finish { nav.replaceAll(Route.Home) } },
                        )
                        Route.Home -> HomeRoute(
                            onPreview = { nav.go(Route.Preview(it, Route.Home)) },
                            onCreate = { nav.go(Route.Create()) },
                            onEdit = { nav.go(Route.Create(editId = it)) },
                            onSettings = { nav.tab(Route.Settings) },
                        )
                        is Route.Create -> CreateRoute(route.editId, route.preselected, onClose = { nav.back() }, onDone = { nav.tab(Route.Home) })
                        is Route.Preview -> PreviewRoute(route.media, onBack = { nav.back() }, onApplied = { nav.tab(Route.Home) })
                        Route.Settings -> SettingsRoute(onCredits = { nav.go(Route.Credits) })
                        Route.Credits -> CreditsScreen(onBack = { nav.back() })
                        Route.Incompatible -> IncompatibleScreen()
                        Route.Explore -> Placeholder(stringResource(R.string.explore_soon))
                        Route.Schedule -> Placeholder(stringResource(R.string.schedule_soon))
                        else -> Placeholder(stringResource(R.string.screen_pending))
                    } }
                }
                if (route in TabRoutes) BottomBar(route, nav::tab)
            }
            ToastHost(toasts, bottom = if (route in TabRoutes) 100.dp else if (route is Route.Create) 112.dp else 28.dp)
        }
    }
}
