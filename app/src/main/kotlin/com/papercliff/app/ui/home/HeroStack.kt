package com.papercliff.app.ui.home

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.render.composeForCompose
import com.papercliff.app.render.steps
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

/** Caja de línea fija: Compose no recorta la línea por debajo de su altura natural, así que se fuerza en sp (respeta la escala de letra). */
internal fun Modifier.fixedLine(size: TextUnit) = layout { m, c ->
    val p = m.measure(c)
    val h = size.roundToPx()
    layout(p.width, h) { p.placeRelative(0, (h - p.height) / 2) }
}

/**
 * Foto con su edición: filtro, desenfoque (API 31+, Compose lo ignora antes), escala `zoom × 1,06 si hay desenfoque`,
 * origen y atenuado (negro encima con alfa `dimPct / 100`: `rgb × (1 − atenuado)`, como el motor).
 */
@Composable
internal fun EditedImage(media: MediaKey, edit: Edit?, modifier: Modifier = Modifier) {
    val e = edit ?: Edit()
    val filter = remember(e.filter) { e.filter.steps().takeIf { it.isNotEmpty() }?.let { ColorFilter.colorMatrix(ColorMatrix(composeForCompose(it))) } }
    val scale = e.zoomPct / 100f * (if (e.blurPx > 0) 1.06f else 1f)
    Image(
        LocalMediaPainter.current(media), contentDescription = null, colorFilter = filter, contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
            .then(if (e.dimPct > 0) Modifier.drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = e.dimPct / 100f)) } else Modifier)
            .then(if (e.blurPx > 0 && Build.VERSION.SDK_INT >= 31) Modifier.blur(e.blurPx.dp) else Modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(e.panX / 100f, e.panY / 100f) },
    )
}

@Composable
private fun FadingPhoto(media: MediaKey?, ui: HomeUiState) {
    Crossfade(media, animationSpec = tween(1_100), label = "foto") { m -> if (m != null) EditedImage(m, ui.edits[m]) }
}

@Composable
private fun Badge(text: String, hPad: Dp) {
    Box(Modifier.background(Color.Black.copy(alpha = .34f), RoundedCornerShape(8.dp)).padding(horizontal = hPad, vertical = 5.dp)) {
        MonoLabel(text, size = 10.sp, trackingEm = .1f, color = Color.White)
    }
}

private val ShadeHero = Brush.verticalGradient(0f to Color.Black.copy(alpha = .28f), .3f to Color.Transparent, .72f to Color.Transparent, 1f to Color.Black.copy(alpha = .3f))
private fun shade(from: Float, to: Float) =
    Brush.verticalGradient(0f to Color.Black.copy(alpha = .25f), from to Color.Transparent, to to Color.Transparent, 1f to Color.Black.copy(alpha = .4f))

/** Prototipo: fila de 468 de alto con la tarjeta grande de 238 de ancho y, al lado, «Siguiente» (268) y «Después». */
@Composable
internal fun HeroStack(ui: HomeUiState, a: HomeActions) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(468.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Hero(ui, a, Modifier.width(238.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SideCard(ui.next, ui, R.string.badge_next, ui.nextIn, shade(.35f, .65f), Modifier.fillMaxWidth().height(268.dp), onClick = a.onSkip)
            SideCard(ui.after, ui, R.string.badge_after, ui.afterIn, shade(.4f, .6f), Modifier.fillMaxWidth().weight(1f), onClick = null)
        }
    }
}

@Composable
private fun Hero(ui: HomeUiState, a: HomeActions, modifier: Modifier) {
    val c = Pc.colors
    val open = { ui.hero?.let(a.onPreview) ?: Unit }
    val desc = stringResource(R.string.home_hero_cd)
    Box(
        modifier.clip(RoundedCornerShape(24.dp)).background(c.surf2)
            // `onTap` espera al posible segundo toque (≈300 ms), como el prototipo con sus 280 ms.
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { a.onHeroDoubleTap() }, onTap = { open() }) }
            .semantics(mergeDescendants = true) { role = Role.Button; onClick(desc) { open(); true } },
    ) {
        FadingPhoto(ui.hero, ui)
        Box(Modifier.fillMaxSize().background(ShadeHero))
        if (ui.hero == null) return@Box
        if (ui.target == Screen.LOCK) {
            Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(ui.lockDate, style = sg(11.5f, FontWeight.Medium, Color.White))
                Spacer(Modifier.height(2.dp))
                BasicText(ui.lockTime, Modifier.fixedLine(62.sp), style = sg(62f, FontWeight.Normal, Color.White, -.05f))
            }
        } else {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 52.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { IconRow(Color.White.copy(alpha = .26f)) }
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 46.dp)) { IconRow(Color.White.copy(alpha = .34f)) }
            Box(Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 16.dp).fillMaxWidth().height(20.dp).background(Color.White.copy(alpha = .3f), RoundedCornerShape(10.dp)))
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Badge(stringResource(R.string.badge_now), 8.dp)
            Spacer(Modifier.weight(1f))
            BasicText(
                ui.heroPos,
                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, color = Color.White, shadow = Shadow(Color.Black.copy(alpha = .4f), Offset(0f, 1f), 4f)),
            )
        }
    }
}

@Composable
private fun IconRow(color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(4) { Box(Modifier.weight(1f).aspectRatio(1f).background(color, RoundedCornerShape(10.dp))) }
    }
}

@Composable
private fun SideCard(media: MediaKey?, ui: HomeUiState, label: Int, time: String, shade: Brush, modifier: Modifier, onClick: (() -> Unit)?) {
    val skipLabel = stringResource(R.string.home_skip)
    Box(
        modifier.clip(RoundedCornerShape(18.dp)).background(Pc.colors.surf2)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = skipLabel, role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {},
    ) {
        FadingPhoto(media, ui)
        Box(Modifier.fillMaxSize().background(shade))
        if (media == null) return@Box
        Box(Modifier.padding(10.dp)) { Badge(stringResource(label), 7.dp) }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 10.dp, end = if (onClick != null) 8.dp else 10.dp, bottom = if (onClick != null) 9.dp else 10.dp), verticalAlignment = Alignment.Bottom) {
            BasicText(time, Modifier.weight(1f), style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, color = Color.White))
            if (onClick != null) PcIcon("skip_next", size = 20.sp, filled = true, color = Color.White)
        }
    }
}
