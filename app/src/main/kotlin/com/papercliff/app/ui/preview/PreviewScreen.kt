package com.papercliff.app.ui.preview

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.papercliff.app.R
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.graph
import com.papercliff.app.ui.components.LocalToasts
import com.papercliff.app.ui.onboarding.bottomPad
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.PcIcon
import java.util.UUID

class PreviewActions(
    val onBack: () -> Unit = {},
    val onMode: (Screen) -> Unit = {},
    val onTool: (PreviewTool) -> Unit = {},
    val onZoom: (Int) -> Unit = {},
    val onPan: (Float, Float) -> Unit = { _, _ -> },
    val onFilter: (FilterName) -> Unit = {},
    val onBlur: (Int) -> Unit = {},
    val onDim: (Int) -> Unit = {},
    val onToggleSheet: () -> Unit = {},
    val onOpenApply: () -> Unit = {},
    val onCloseApply: () -> Unit = {},
    val onApplyTarget: (ApplyTarget) -> Unit = {},
    val onToggleKeep: () -> Unit = {},
    val onApply: () -> Unit = {},
)

/**
 * Conecta el modelo con la pantalla. El modelo va por entrada en la ruta (como Crear): abrir otra vez la misma foto
 * vuelve a empezar desde su edición guardada. Al aplicar, el aviso sale en Inicio.
 */
@Composable
fun PreviewRoute(media: MediaKey, onBack: () -> Unit, onApplied: () -> Unit) {
    val context = LocalContext.current
    val key = rememberSaveable { UUID.randomUUID().toString() }
    val vm = viewModel<PreviewViewModel>(key = key, factory = viewModelFactory {
        initializer {
            val g = context.graph()
            PreviewViewModel(media, g.carousels, g.edits, g.engineHub, SystemClockSource, context.applicationContext.resources)
        }
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val mock by vm.mock.collectAsStateWithLifecycle()
    val toasts = LocalToasts.current
    LaunchedEffect(vm) { vm.toasts.collect { toasts.show(it) } }
    LaunchedEffect(vm) { vm.done.collect { toasts.show(it); onApplied() } }
    BackHandler(ui.applyOpen) { vm.closeApply() }
    WhiteStatusBarIcons()
    val actions = remember(vm, onBack) {
        PreviewActions(
            onBack = onBack, onMode = vm::setMode, onTool = vm::setTool, onZoom = vm::setZoom, onPan = vm::pan, onFilter = vm::setFilter,
            onBlur = vm::setBlur, onDim = vm::setDim, onToggleSheet = vm::toggleSheet, onOpenApply = vm::openApply,
            onCloseApply = vm::closeApply, onApplyTarget = vm::setApplyTarget, onToggleKeep = vm::toggleKeep, onApply = vm::confirmApply,
        )
    }
    PreviewScreen(ui, mock, actions)
}

/** La foto llega hasta arriba, así que la hora y los iconos de la barra de estado van en blanco, como en el prototipo. */
@Composable
private fun WhiteStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}

/**
 * Prototipo (05 Vista previa): la foto ocupa toda la pantalla, también detrás de la barra de estado, como el fondo real;
 * encima, la maqueta del bloqueo o del inicio, la barra con atrás y Bloqueo/Inicio, la hoja de herramientas y, al
 * aplicar, la hoja «Aplicar en». Las posiciones del prototipo cuentan desde debajo de sus 36 dp de barra de estado.
 */
@Composable
fun PreviewScreen(ui: PreviewUi, mock: PreviewMock, a: PreviewActions = PreviewActions()) {
    val top = maxOf(36.dp, WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
    val bottom = bottomPad(30.dp)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().then(if (ui.applyOpen) Modifier.clearAndSetSemantics {} else Modifier)) {
            LocalPreviewSurface.current(PreviewSpec(ui.media, ui.edit), Modifier.fillMaxSize())
            if (ui.tool == PreviewTool.FRAME) {
                Box(Modifier.fillMaxSize().pointerInput(a) { detectDragGestures { change, drag -> change.consume(); a.onPan(drag.x / size.width, drag.y / size.width) } })
            }
            // Decorativo: TalkBack no lee la hora ni la tarjeta de la maqueta.
            Box(Modifier.fillMaxSize().padding(top = top).clearAndSetSemantics {}) {
                if (ui.mode == Screen.LOCK) LockMock(mock, !ui.sheetOpen, bottom) else HomeMock(mock, !ui.sheetOpen, bottom)
            }
            TopBar(ui.mode, a, Modifier.padding(top = top + 8.dp))
            ToolSheet(ui, a, Modifier.align(Alignment.BottomCenter))
        }
        if (ui.applyOpen) ApplySheet(ui, a)
    }
}

/** Prototipo: a 10 bajo la barra de estado, atrás de 44 y Bloqueo/Inicio (opciones de 34 en una pista de 40), sobre negro al 32 %. */
@Composable
private fun TopBar(mode: Screen, a: PreviewActions, modifier: Modifier) {
    val glass = Color.Black.copy(alpha = .32f)
    Row(modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        // Zona táctil de 48 alrededor del botón de 44.
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = a.onBack), contentAlignment = Alignment.Center) {
            Box(Modifier.size(44.dp).background(glass, CircleShape), contentAlignment = Alignment.Center) {
                PcIcon("arrow_back", size = 22.sp, color = Color.White, contentDescription = stringResource(R.string.back))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.selectableGroup().drawBehind {
                val track = 40.dp.toPx()
                drawRoundRect(glass, Offset(0f, (size.height - track) / 2), Size(size.width, track), CornerRadius(14.dp.toPx()))
            }.padding(horizontal = 3.dp),
        ) {
            listOf(Screen.LOCK to R.string.screen_lock, Screen.HOME to R.string.screen_home).forEach { (screen, label) ->
                val on = mode == screen
                Box(Modifier.heightIn(min = 48.dp).selectable(on, role = Role.RadioButton) { a.onMode(screen) }, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.height(34.dp).background(if (on) Color.White.copy(alpha = .94f) else Color.Transparent, RoundedCornerShape(11.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) { BasicText(stringResource(label), style = sg(14f, FontWeight.Medium, if (on) Color(0xFF17181C) else Color.White)) }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.size(48.dp))
    }
}
