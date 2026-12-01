package com.papercliff.app.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.papercliff.app.R
import com.papercliff.app.media.MediaPermissions
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.ui.components.PrimaryButton
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun granted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** Con acceso parcial (API 34+) basta uno de los permisos de la galería; sin API 33 las notificaciones ya cuentan como concedidas. */
@Composable
fun PermsScreen(vm: OnboardingViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val ui by vm.perms.collectAsState()
    fun refresh() = vm.refresh(
        photosGranted = MediaPermissions.required(Build.VERSION.SDK_INT).any { granted(context, it) },
        wallpaperActive = LiveWallpaper.isActive(context),
        notificationsGranted = Build.VERSION.SDK_INT < 33 || granted(context, Manifest.permission.POST_NOTIFICATIONS),
    )
    // Al volver del selector de fondos o de Ajustes (ON_RESUME) se vuelve a comprobar todo.
    LifecycleResumeEffect(Unit) { refresh(); onPauseOrDispose {} }
    // Tras dos negativas Android ya no muestra el diálogo: se manda al usuario a los ajustes de la app.
    var blocked by remember { mutableStateOf(emptySet<String>()) }
    fun afterRequest(key: String, permissions: List<String>) {
        refresh()
        val activity = context.findActivity() ?: return
        val denied = permissions.none { granted(context, it) } && permissions.none { activity.shouldShowRequestPermissionRationale(it) }
        blocked = if (denied) blocked + key else blocked - key
    }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { afterRequest(PERM_PHOTOS, it.keys.toList()) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { afterRequest(PERM_NOTIFICATIONS, listOf(Manifest.permission.POST_NOTIFICATIONS)) }
    PermsContent(
        ui,
        blocked = blocked,
        onRow = {
            if (it in blocked) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                return@PermsContent
            }
            when (it) {
                PERM_PHOTOS -> photos.launch(MediaPermissions.required(Build.VERSION.SDK_INT))
                PERM_WALLPAPER -> context.startActivity(LiveWallpaper.chooserIntent(context))
                PERM_NOTIFICATIONS -> notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onBack = onBack,
        onContinue = onContinue,
    )
}

@Composable
fun PermsContent(ui: PermsUi, onRow: (String) -> Unit, onBack: () -> Unit, onContinue: () -> Unit, blocked: Set<String> = emptySet()) {
    val c = Pc.colors
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 8.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Box(Modifier.weight(1f))
            StepCounter(stringResource(R.string.step_2))
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp)) {
            OnbTitle(stringResource(R.string.perms_title))
            OnbBody(stringResource(R.string.perms_body), Modifier.padding(top = 12.dp))
            Rows(ui.required, 0, blocked, onRow, Modifier.padding(top = 22.dp))
            MonoLabel(stringResource(R.string.perms_optional), modifier = Modifier.padding(top = 28.dp))
            Rows(ui.optional, ui.required.size, blocked, onRow, Modifier.padding(top = 8.dp))
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PcIcon("info", size = 18.sp, color = c.ink2)
                BasicText(stringResource(R.string.perms_note), style = sg(13f, color = c.ink2, lineHeight = 1.45.em))
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomPad(34.dp)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.perms_continue), onContinue, enabled = ui.canContinue)
            BasicText(
                ui.footer, Modifier.fillMaxWidth(),
                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.5.sp, color = c.ink2, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun Rows(rows: List<PermRow>, firstIndex: Int, blocked: Set<String>, onRow: (String) -> Unit, modifier: Modifier) {
    val line = Pc.colors.line
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        rows.forEachIndexed { i, r -> PermRowView(r, "%02d".format(firstIndex + i + 1), r.key in blocked && !r.granted, onRow) }
    }
}

@Composable
private fun PermRowView(r: PermRow, number: String, blocked: Boolean, onRow: (String) -> Unit) {
    val c = Pc.colors
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(number, Modifier.width(22.dp), style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, color = c.ink2))
            Column(Modifier.weight(1f)) {
                BasicText(r.title, style = sg(17f, FontWeight.SemiBold, c.ink, -.01f))
                BasicText(r.why, Modifier.padding(top = 3.dp), style = sg(14f, color = c.ink2, lineHeight = 1.4.em, lineBreak = LineBreak.Paragraph))
                if (blocked) BasicText(stringResource(R.string.perm_blocked_hint), Modifier.padding(top = 3.dp), style = sg(14f, FontWeight.Medium, c.accInk, lineHeight = 1.4.em))
            }
            // Área táctil de 48 dp alrededor del botón visual de 40.
            Box(
                Modifier.heightIn(min = 48.dp).clickable(enabled = !r.granted, role = Role.Button) { onRow(r.key) }.padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bg = if (r.granted) Color.Transparent else c.ink
                Row(
                    Modifier.height(40.dp).sizeIn(minWidth = 92.dp).background(bg, RoundedCornerShape(12.dp))
                        .border(1.dp, bg, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val fg = if (r.granted) c.accInk else c.bg
                    if (r.granted) PcIcon("check", size = 18.sp, color = fg)
                    BasicText(if (blocked) stringResource(R.string.perm_open_settings) else r.button, style = sg(14f, FontWeight.SemiBold, fg))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
    }
}
