package com.papercliff.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.papercliff.app.R
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.data.LockScreenMode
import com.papercliff.app.graph
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.components.LocalToasts
import com.papercliff.app.ui.components.PcChip
import com.papercliff.app.ui.components.PcSwitch
import com.papercliff.app.ui.components.Segmented
import com.papercliff.app.ui.home.fixedLine
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.ThemeMode

class SettingsActions(
    val onToggleLow: () -> Unit = {},
    val onThreshold: (Int) -> Unit = {},
    val onToggleOffOnly: () -> Unit = {},
    val onAddWidget: () -> Unit = {},
    val onAddTile: () -> Unit = {},
    val onToggleDoubleTap: () -> Unit = {},
    val onLockMode: (LockScreenMode) -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    /** Índice de la fila de permisos: 0 fotos, 1 fondo animado, 2 notificaciones. */
    val onPerm: (Int) -> Unit = {},
    val onCredits: () -> Unit = {},
)

/** Conecta el modelo con la pantalla: avisos, permisos al volver a la app y las pantallas del sistema a las que lleva «Permitir». */
@Composable
fun SettingsRoute(onCredits: () -> Unit) {
    val context = LocalContext.current
    val vm = viewModel<SettingsViewModel>(factory = viewModelFactory {
        initializer {
            val g = context.graph()
            val app: Context = context.applicationContext
            SettingsViewModel(g.settings, g.carousels, g.usage, g.engineHub, SystemClockSource, app.resources, AndroidSettingsSystem(app))
        }
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val toasts = LocalToasts.current
    LaunchedEffect(vm) { vm.toasts.collect { toasts.show(it) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }
    val actions = remember(vm, onCredits) {
        SettingsActions(
            onToggleLow = vm::toggleLowBattery, onThreshold = vm::setThreshold, onToggleOffOnly = vm::toggleScreenOffOnly,
            onAddWidget = vm::addWidget, onAddTile = vm::addTile, onToggleDoubleTap = vm::toggleDoubleTap, onLockMode = vm::setLockMode,
            onTheme = vm::setTheme, onCredits = onCredits,
            // Tras una negativa permanente solo la pantalla del sistema sirve; el fondo animado abre su selector.
            onPerm = { i ->
                context.startActivity(
                    if (i == 1) LiveWallpaper.chooserIntent(context)
                    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            },
        )
    }
    SettingsScreen(ui, actions)
}

@Composable
fun SettingsScreen(ui: SettingsUi, a: SettingsActions = SettingsActions()) {
    val c = Pc.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 26.dp)) {
        BasicText(
            stringResource(R.string.tab_settings), Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).fixedLine((46 * .95f).sp),
            style = sg(46f, FontWeight.Medium, c.ink, -.05f),
        )
        BatteryCard(ui)
        Section(R.string.settings_sec_saver) {
            SwitchRow(stringResource(R.string.settings_low), ui.lowDesc, ui.lowOn, a.onToggleLow)
            if (ui.lowOn) {
                // PcChip lleva 48 dp de zona táctil alrededor de su chip de 36: se compensa para que el hueco siga siendo el del prototipo.
                Row(Modifier.fillMaxWidth().offset(y = (-6).dp).padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 20, 30).forEach { PcChip("$it %", ui.threshold == it, { a.onThreshold(it) }, modifier = Modifier.weight(1f), stretch = true) }
                }
            }
            Line()
            SwitchRow(stringResource(R.string.settings_off_only), stringResource(R.string.settings_off_only_desc), ui.screenOffOnly, a.onToggleOffOnly)
            Line()
        }
        Section(R.string.settings_sec_quick) {
            WidgetMock(ui)
            Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 11.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(stringResource(R.string.settings_widget), style = sg(14f, color = c.ink2))
                SmallButton(stringResource(R.string.settings_widget_add), a.onAddWidget)
            }
            Line()
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                TileMock(ui.widgetCarousel)
                BasicText(stringResource(R.string.settings_tile), Modifier.weight(1f), style = sg(13f, color = c.ink2, lineHeight = 1.35.em))
                SmallButton(stringResource(R.string.settings_add), a.onAddTile)
            }
            Line()
            SwitchRow(stringResource(R.string.settings_dbl), stringResource(R.string.settings_dbl_desc), ui.doubleTap, a.onToggleDoubleTap, note = stringResource(R.string.settings_dbl_note))
            Line()
        }
        Section(R.string.settings_sec_lock) {
            Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Segmented(LockScreenMode.entries.map { it.label }, ui.lockMode.label, { l -> a.onLockMode(LockScreenMode.entries.first { it.label == l }) })
                BasicText(ui.lockModeDesc, style = sg(13f, color = c.ink2))
            }
            Line()
        }
        Section(R.string.settings_sec_look) {
            Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(stringResource(R.string.settings_theme), style = sg(16f, FontWeight.SemiBold, c.ink))
                Segmented(ThemeMode.entries.map { it.label }, ui.theme.label, { l -> a.onTheme(ThemeMode.entries.first { it.label == l }) })
            }
            Line()
        }
        Section(R.string.settings_sec_perms) {
            ui.perms.forEachIndexed { i, p ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).then(if (p.granted) Modifier else Modifier.clickable(role = Role.Button) { a.onPerm(i) }),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(p.label, style = sg(15f, color = c.ink))
                    BasicText(p.value, style = sg(14f, FontWeight.Medium, if (p.granted) c.ink2 else c.accInk))
                }
                Line()
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = a.onCredits).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(stringResource(R.string.settings_credits), style = sg(15f, color = c.ink))
            PcIcon("chevron_right", size = 22.sp, color = c.ink2)
        }
        BasicText(
            stringResource(R.string.settings_footer), Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp),
            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, letterSpacing = .06.em, color = c.ink2),
        )
    }
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 32.dp)) {
        MonoLabel(stringResource(title))
        content()
    }
}

@Composable
private fun Line() { Box(Modifier.fillMaxWidth().height(1.dp).background(Pc.colors.line)) }

/** Toda la fila es el interruptor; TalkBack lee título y descripción con el estado. */
@Composable
private fun SwitchRow(title: String, desc: String, checked: Boolean, onToggle: () -> Unit, note: String? = null) {
    val c = Pc.colors
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = { onToggle() }).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = sg(16f, FontWeight.SemiBold, c.ink))
            BasicText(desc, Modifier.padding(top = 3.dp), style = sg(13f, color = c.ink2))
            note?.let { BasicText(it, Modifier.padding(top = 6.dp), style = sg(13f, color = c.ink2, lineHeight = 1.35.em)) }
        }
        PcSwitch(checked, onToggle, Modifier.clearAndSetSemantics {})
    }
}

/** Botón de 38 de alto con zona táctil de 48 (prototipo: relleno 14, radio 12, `surf2`, 14 sp peso 600). */
@Composable
private fun SmallButton(label: String, onClick: () -> Unit) {
    val c = Pc.colors
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.height(38.dp).background(c.surf2, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            BasicText(label, style = sg(14f, FontWeight.SemiBold, c.ink))
        }
    }
}

/** Maqueta del widget con el carrusel del bloqueo (decorativa: la cuenta atrás cambia cada segundo y no es para TalkBack). */
@Composable
private fun WidgetMock(ui: SettingsUi) {
    Box(
        Modifier.padding(top = 12.dp).fillMaxWidth().height(164.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF222222))
            .clearAndSetSemantics {},
    ) {
        ui.widgetImage?.let { Image(LocalMediaPainter.current(it), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .58f), Color.Black.copy(alpha = .12f)))))
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(stringResource(R.string.app_name), size = 10.5.sp, color = Color.White)
                BasicText(ui.widgetCarousel, Modifier.alpha(.9f), style = sg(12f, color = Color.White))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    BasicText(stringResource(R.string.preview_next_in), Modifier.alpha(.9f), style = sg(13f, color = Color.White))
                    BasicText(
                        ui.countdown, Modifier.padding(top = 4.dp).fixedLine(44.sp),
                        style = sg(44f, FontWeight.Medium, Color.White, -.05f).copy(fontFeatureSettings = "tnum"),
                    )
                }
                Box(Modifier.size(52.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    PcIcon("skip_next", size = 26.sp, filled = true, color = Color(0xFF17181C))
                }
            }
        }
    }
}

/** Maqueta del mosaico de Ajustes rápidos: 56 de alto, radio 20, `accSoft`. */
@Composable
private fun TileMock(carousel: String) {
    val c = Pc.colors
    Row(
        Modifier.height(56.dp).background(c.accSoft, RoundedCornerShape(20.dp)).padding(start = 12.dp, end = 16.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PcIcon("autorenew", size = 22.sp, color = c.accInk)
        Column {
            BasicText(stringResource(R.string.settings_tile_name), style = sg(13f, FontWeight.SemiBold, c.accInk, lineHeight = 1.2.em))
            BasicText(carousel, Modifier.alpha(.9f), maxLines = 1, style = sg(11.5f, color = c.accInk, lineHeight = 1.25.em))
        }
    }
}
