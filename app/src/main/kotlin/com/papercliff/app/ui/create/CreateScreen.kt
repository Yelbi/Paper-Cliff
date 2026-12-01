package com.papercliff.app.ui.create

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.papercliff.app.R
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Transition
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.graph
import com.papercliff.app.ui.components.LocalToasts
import com.papercliff.app.ui.components.PcSwitch
import com.papercliff.app.ui.onboarding.OnbTitle
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import java.util.Locale
import java.util.UUID

class CreateActions(
    val onClose: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onPickAlbum: (AlbumRef) -> Unit = {},
    val onToggleWholeAlbum: () -> Unit = {},
    val onToggle: (MediaKey) -> Unit = {},
    val onInterval: (Int) -> Unit = {},
    val onOrder: (Order) -> Unit = {},
    val onTransition: (Transition) -> Unit = {},
    val onTrigger: (TriggerKind) -> Unit = {},
    val onTarget: (Target) -> Unit = {},
    val onName: (String) -> Unit = {},
    val onBlur: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onNext: () -> Unit = {},
)

/**
 * Conecta el modelo con la pantalla. El modelo se guarda por entrada en la ruta (y no por `editId`), así que abrir
 * Crear otra vez empieza un flujo nuevo; la clave sobrevive a girar la pantalla.
 */
@Composable
fun CreateRoute(editId: Long?, preselected: List<MediaKey>, onClose: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val key = rememberSaveable { UUID.randomUUID().toString() }
    val vm = viewModel<CreateViewModel>(key = key, factory = viewModelFactory {
        initializer {
            val g = context.graph()
            CreateViewModel(editId, preselected, g.media, g.carousels, g.engineHub, context.applicationContext.resources)
        }
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val toasts = LocalToasts.current
    LaunchedEffect(vm) { vm.toasts.collect { toasts.show(it) } }
    LaunchedEffect(vm) { vm.done.collect { toasts.show(it); onDone() } }
    BackHandler(ui.step > 1) { vm.back() }
    val actions = remember(vm, onClose) {
        CreateActions(
            onClose = onClose, onDelete = vm::delete, onPickAlbum = vm::pickAlbum, onToggleWholeAlbum = vm::toggleWholeAlbum,
            onToggle = vm::toggle, onInterval = vm::setInterval, onOrder = vm::setOrder, onTransition = vm::setTransition,
            onTrigger = vm::toggleTrigger, onTarget = vm::setTarget, onName = vm::setName, onBlur = vm::toggleBlurOnHome,
            onBack = vm::back, onNext = vm::next,
        )
    }
    CreateScreen(ui, actions, vm.partialNotice, vm.homeCover)
}

@Composable
fun CreateScreen(ui: CreateUi, a: CreateActions = CreateActions(), partialNotice: String? = null, homeCover: MediaKey? = null) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(ui, a, onDelete = { confirmDelete = true })
        Progress(ui.step)
        Box(Modifier.weight(1f)) {
            when (ui.step) {
                1 -> Step1Photos(ui, a, partialNotice)
                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp)) {
                    StepHeader(ui)
                    Column(Modifier.padding(top = 24.dp)) { if (ui.step == 2) Step2Rhythm(ui, a) else Step3Target(ui, a, homeCover) }
                }
            }
        }
        Footer(ui, a)
    }
    if (confirmDelete) DeleteDialog(ui.name, onConfirm = { confirmDelete = false; a.onDelete() }, onDismiss = { confirmDelete = false })
}

@Composable
private fun TopBar(ui: CreateUi, a: CreateActions, onDelete: () -> Unit) {
    val c = Pc.colors
    Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = if (ui.editing) 8.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton("close", stringResource(R.string.create_close), a.onClose)
        BasicText(
            ui.kicker.uppercase(Locale.ROOT), Modifier.weight(1f).padding(start = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = .1.em, color = c.ink2),
        )
        if (ui.editing) IconButton("delete", stringResource(R.string.create_delete), onDelete)
    }
}

/** Área táctil de 48 con el icono de 24. */
@Composable
private fun IconButton(icon: String, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClickLabel = description, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        PcIcon(icon, size = 24.sp, color = Pc.colors.ink)
    }
}

@Composable
private fun Progress(step: Int) {
    val c = Pc.colors
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { Box(Modifier.weight(1f).height(3.dp).background(if (it < step) c.ink else c.line, RoundedCornerShape(2.dp))) }
    }
}

@Composable
internal fun StepHeader(ui: CreateUi) {
    OnbTitle(ui.title, size = 38f)
    BasicText(ui.sub, Modifier.padding(top = 10.dp), style = sg(15f, color = Pc.colors.ink2, lineHeight = 1.45.em, lineBreak = LineBreak.Paragraph))
}

@Composable
private fun Footer(ui: CreateUi, a: CreateActions) {
    val c = Pc.colors
    Row(
        Modifier.fillMaxWidth().background(c.bg)
            .hairline(c.line, top = true)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = 20.dp)))
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ui.step > 1) {
            Box(
                Modifier.size(54.dp).border(1.dp, c.lineStrong, RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = stringResource(R.string.create_back), role = Role.Button, onClick = a.onBack),
                contentAlignment = Alignment.Center,
            ) { PcIcon("arrow_back", size = 24.sp, color = c.ink) }
        }
        BasicText(ui.footNote, Modifier.weight(1f), style = sg(14f, color = c.ink2))
        Row(
            Modifier.height(54.dp).alpha(if (ui.nextEnabled) 1f else .35f)
                .background(c.ink, RoundedCornerShape(16.dp))
                .clickable(enabled = ui.nextEnabled, role = Role.Button, onClick = a.onNext)
                .padding(start = 22.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(ui.nextLabel, style = sg(16f, FontWeight.SemiBold, c.bg))
            PcIcon(if (ui.step < 3) "arrow_forward" else "check", size = 20.sp, color = c.bg)
        }
    }
}

/** Fila con título, texto y interruptor; el icono, el relleno y la línea inferior son opcionales según el sitio. */
@Composable
internal fun SwitchRow(
    title: String, desc: String, checked: Boolean, onToggle: () -> Unit,
    icon: String? = null, padding: Dp = 14.dp, divider: Boolean = true, titleSize: Float = 15.5f,
) {
    val c = Pc.colors
    Row(
        Modifier.fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = { onToggle() })
            .then(if (divider) Modifier.hairline(c.line) else Modifier)
            .padding(vertical = padding),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Box(Modifier.size(40.dp).background(c.surf2, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { PcIcon(it, size = 21.sp, color = c.ink) }
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = sg(titleSize, FontWeight.SemiBold, c.ink))
            BasicText(desc, Modifier.padding(top = 2.dp), style = sg(13f, color = c.ink2, lineHeight = 1.35.em))
        }
        PcSwitch(checked, onToggle)
    }
}

@Composable
private fun DeleteDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = Pc.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surf,
        title = { BasicText(stringResource(R.string.create_delete_title, name), style = sg(18f, FontWeight.SemiBold, c.ink)) },
        confirmButton = { DialogButton(stringResource(R.string.create_delete), onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.create_cancel), onDismiss) },
    )
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        BasicText(text, style = sg(15f, FontWeight.SemiBold, Pc.colors.accInk))
    }
}

/** Línea de 1 dp arriba o abajo, dibujada sin cambiar el tamaño. */
internal fun Modifier.hairline(color: Color, top: Boolean = false) = drawBehind {
    val h = 1.dp.toPx()
    drawRect(color, Offset(0f, if (top) 0f else size.height - h), Size(size.width, h))
}
