package com.papercliff.app.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.map
import com.papercliff.app.R
import com.papercliff.app.battery.BatteryModel
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.graph
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.ui.components.LocalToasts
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

class HomeActions(
    val onSetTarget: (Screen) -> Unit = {},
    val onPreview: (MediaKey) -> Unit = {},
    val onHeroDoubleTap: () -> Unit = {},
    val onTogglePause: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onToggleTrigger: (TriggerKind) -> Unit = {},
    val onPickCarousel: (Long) -> Unit = {},
    val onCreate: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onActivate: () -> Unit = {},
    val onAppSettings: () -> Unit = {},
)

/** Conecta el modelo de vista con la pantalla: avisos, comprobación del fondo al reanudar y navegación. */
@Composable
fun HomeRoute(onPreview: (MediaKey) -> Unit, onCreate: () -> Unit, onEdit: (Long) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val vm = viewModel<HomeViewModel>(factory = viewModelFactory {
        initializer {
            val g = context.graph()
            val app: Context = context.applicationContext
            HomeViewModel(g.carousels, g.edits, g.settings, g.engineHub, SystemClockSource, app.resources, isWallpaperActive = { LiveWallpaper.isActive(app) },
                batteryPct = g.usage.last24h().map(BatteryModel::dayPct))
        }
    })
    val ui by vm.state.collectAsStateWithLifecycle()
    val toasts = LocalToasts.current
    LaunchedEffect(vm) { vm.toasts.collect { toasts.show(it) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.onResume() }
    val actions = remember(vm, ui.target, ui.carouselName) {
        HomeActions(
            onSetTarget = vm::setTarget, onPreview = onPreview, onHeroDoubleTap = vm::heroDoubleTap, onTogglePause = vm::togglePause,
            onSkip = vm::skip, onToggleTrigger = vm::toggleTrigger, onPickCarousel = vm::pickCarousel, onCreate = onCreate,
            onEdit = { vm.editId()?.let(onEdit) }, onSettings = onSettings,
            onActivate = { context.startActivity(LiveWallpaper.chooserIntent(context)) },
            onAppSettings = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            },
        )
    }
    HomeScreen(ui, actions)
}

@Composable
fun HomeScreen(ui: HomeUiState, a: HomeActions = HomeActions()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Header(a)
        ui.banner?.let { StatusBanner(it, a) }
        TargetRow(ui, a)
        if (ui.myCarousels.isEmpty()) EmptyHero(a) else HeroStack(ui, a)
        if (ui.carouselName.isNotEmpty()) CountdownBlock(ui, a)
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 34.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
            if (ui.carouselName.isNotEmpty()) CarouselCard(ui, a)
        }
        Spacer(Modifier.height(32.dp))
        if (ui.myCarousels.isNotEmpty()) MyCarousels(ui, a)
        Spacer(Modifier.height(32.dp))
        BatteryCard(ui.batteryLine, a.onSettings)
    }
}

@Composable
private fun Header(a: HomeActions) {
    val c = Pc.colors
    Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(stringResource(R.string.app_name), Modifier.weight(1f), style = sg(21f, FontWeight.SemiBold, c.ink, -.035f))
        // Área táctil de 48 con el botón visual de 44.
        Box(Modifier.size(48.dp).clickable(onClickLabel = stringResource(R.string.home_new_carousel), role = Role.Button, onClick = a.onCreate), contentAlignment = Alignment.Center) {
            Box(Modifier.size(44.dp).background(c.surf2, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { PcIcon("add", size = 24.sp, color = c.ink) }
        }
    }
}

@Composable
private fun TargetRow(ui: HomeUiState, a: HomeActions) {
    val c = Pc.colors
    val paused = ui.live == LiveState.PAUSED
    // Cada opción tiene 48 dp de alto táctil; la pista visual (40) y la opción (34) mantienen el tamaño del prototipo.
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.offset(y = (-2).dp).drawBehind {
                drawRoundRect(c.surf2, Offset(0f, 4.dp.toPx()), Size(size.width, 40.dp.toPx()), CornerRadius(12.dp.toPx()))
            }.padding(horizontal = 3.dp),
        ) {
            listOf(Screen.LOCK to ("lock" to R.string.screen_lock), Screen.HOME to ("home" to R.string.screen_home)).forEach { (screen, v) ->
                val on = ui.target == screen
                val shape = RoundedCornerShape(9.dp)
                val fg = if (on) c.ink else c.ink2
                Box(Modifier.heightIn(min = 48.dp).selectable(on, role = Role.RadioButton) { a.onSetTarget(screen) }, contentAlignment = Alignment.Center) {
                    Row(
                        Modifier.height(34.dp).then(if (on) Modifier.shadow(1.dp, shape) else Modifier).background(if (on) c.surf else Color.Transparent, shape)
                            .padding(start = 11.dp, end = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PcIcon(v.first, size = 18.sp, color = fg)
                        BasicText(stringResource(v.second), style = sg(14f, FontWeight.Medium, fg))
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.offset(y = (-2).dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(if (paused) c.ink2 else c.acc, RoundedCornerShape(4.dp)))
            Spacer(Modifier.size(7.dp))
            MonoLabel(stringResource(if (paused) R.string.live_paused else R.string.live_running), trackingEm = .1f)
        }
    }
}

/** Sin carruseles: recuadro discontinuo que lleva a crear el primero. */
@Composable
private fun EmptyHero(a: HomeActions) {
    val c = Pc.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(468.dp)
            .drawBehind { drawRoundRect(c.lineDashed, cornerRadius = CornerRadius(24.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())))) }
            .clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = a.onCreate),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        PcIcon("add", size = 32.sp, color = c.ink2)
        BasicText(stringResource(R.string.home_create_first), style = sg(16f, FontWeight.Medium, c.ink2))
    }
}

@Composable
private fun StatusBanner(b: Banner, a: HomeActions) {
    val c = Pc.colors
    val text = when (b) {
        Banner.NotActive -> stringResource(R.string.banner_not_active)
        Banner.NoPermission -> stringResource(R.string.banner_no_permission)
        is Banner.NoItems -> stringResource(R.string.banner_no_items, b.name)
        Banner.BatteryPaused -> stringResource(R.string.banner_battery)
        Banner.PendingScreenOff -> return // solo cambia la etiqueta de la cuenta atrás
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp).background(c.accSoft, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PcIcon("info", size = 20.sp, filled = true, color = c.accInk)
        BasicText(text, Modifier.weight(1f).padding(vertical = 6.dp), style = sg(14f, FontWeight.Medium, c.accInk, lineHeight = 1.35.em))
        val action = when (b) {
            Banner.NotActive -> R.string.banner_activate to a.onActivate
            Banner.NoPermission -> R.string.perm_open_settings to a.onAppSettings
            else -> null
        }
        if (action != null) {
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = action.second).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                BasicText(stringResource(action.first), style = sg(14f, FontWeight.SemiBold, c.accInk))
            }
        }
    }
}

/** Prototipo: relleno 14/16, radio 16, `surf2`; la cifra de batería va en negrita. */
@Composable
private fun BatteryCard(line: String, onClick: () -> Unit) {
    val c = Pc.colors
    val text = remember(line) {
        buildAnnotatedString {
            val m = Regex("≈ [\\d.,]+ %").find(line)
            if (m == null) append(line) else {
                append(line.substring(0, m.range.first))
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(m.value) }
                append(line.substring(m.range.last + 1))
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(16.dp)).background(c.surf2).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PcIcon("eco", size = 22.sp, filled = true, color = c.accInk)
        BasicText(text, Modifier.weight(1f), style = sg(14f, color = c.ink, lineHeight = 1.35.em))
        PcIcon("chevron_right", size = 22.sp, color = c.ink2)
    }
}
