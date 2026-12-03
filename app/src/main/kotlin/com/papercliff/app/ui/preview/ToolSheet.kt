package com.papercliff.app.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.render.composeForCompose
import com.papercliff.app.render.steps
import com.papercliff.app.ui.components.LocalMediaPainter
import com.papercliff.app.ui.components.PrimaryButton
import com.papercliff.app.ui.home.fixedLine
import com.papercliff.app.ui.onboarding.bottomPad
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import kotlin.math.roundToInt

/**
 * Prototipo: hoja `surf` con radio 28 arriba y relleno inferior de 30; asa de 26 de alto que la pliega; herramientas
 * de 60 y su contenido en 108; «Aplicar fondo» de 54.
 */
@Composable
internal fun ToolSheet(ui: PreviewUi, a: PreviewActions, modifier: Modifier = Modifier) {
    val c = Pc.colors
    Column(
        modifier.fillMaxWidth().background(c.surf, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .pointerInput(Unit) {} // que un arrastre que empieza en la hoja no mueva la foto
            .padding(bottom = bottomPad(30.dp)),
    ) {
        Handle(ui.sheetOpen, a.onToggleSheet)
        if (ui.sheetOpen) {
            Row(Modifier.padding(horizontal = 20.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewTool.entries.forEach { t ->
                    val on = ui.tool == t
                    val fg = if (on) c.ink else c.ink2
                    Column(
                        Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(14.dp)).background(if (on) c.surf2 else Color.Transparent)
                            .selectable(on, role = Role.Tab) { a.onTool(t) },
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PcIcon(t.icon, size = 22.sp, color = fg, modifier = Modifier.fixedLine(22.sp))
                        BasicText(t.label, style = sg(12f, FontWeight.Medium, fg))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 108.dp), contentAlignment = Alignment.CenterStart) {
                when (ui.tool) {
                    PreviewTool.FRAME -> FrameTool(ui, a)
                    PreviewTool.FILTERS -> FilterTool(ui, a)
                    PreviewTool.BLUR -> BlurTool(ui, a)
                }
            }
        }
        Box(Modifier.padding(horizontal = 20.dp)) { PrimaryButton(stringResource(R.string.preview_apply), a.onOpenApply, height = 54.dp, textSize = 16.sp) }
    }
}

/** Asa de 36×4 en una fila de 26 de alto; la zona de toque mide 48 y sobresale 11 por arriba y por abajo. */
@Composable
private fun Handle(open: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .layout { m, k ->
                val p = m.measure(k.copy(minHeight = 48.dp.roundToPx(), maxHeight = 48.dp.roundToPx()))
                layout(p.width, 26.dp.roundToPx()) { p.place(0, (26.dp.roundToPx() - p.height) / 2) }
            }
            .clickable(onClickLabel = stringResource(if (open) R.string.preview_hide_tools else R.string.preview_show_tools), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(36.dp, 4.dp).background(Pc.colors.ink.copy(alpha = .2f), RoundedCornerShape(2.dp))) }
}

private val Mono12: TextStyle @Composable get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = Pc.colors.ink2)

@Composable
private fun PcSlider(value: Int, range: IntRange, label: String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Pc.colors
    // El valor manda el modelo: el estado solo lo refleja, como hace por dentro la versión de `Slider` con `value`.
    val state = remember(range) { SliderState(value.toFloat(), 0, range.first.toFloat()..range.last.toFloat()) }
    state.value = value.toFloat()
    Slider(
        state, onValueChange = { onChange(it.roundToInt()) }, modifier = modifier.semantics { contentDescription = label },
        colors = SliderDefaults.colors(thumbColor = c.acc, activeTrackColor = c.acc, inactiveTrackColor = c.off),
    )
}

/** Zoom de 100 a 200 % y la pista de encuadre. */
@Composable
private fun FrameTool(ui: PreviewUi, a: PreviewActions) {
    val c = Pc.colors
    val zoom = stringResource(R.string.preview_zoom)
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(zoom, style = sg(14f, FontWeight.Medium, c.ink))
            BasicText(stringResource(R.string.preview_pct, ui.edit.zoomPct), style = Mono12)
        }
        PcSlider(ui.edit.zoomPct, 100..200, zoom, a.onZoom, Modifier.fillMaxWidth())
        BasicText(ui.frameHint, style = sg(13f, color = c.ink2))
    }
}

/** Las seis miniaturas con su filtro (aproximado con `ColorMatrix`, como en Inicio); la elegida lleva un aro `acc`. */
@Composable
private fun FilterTool(ui: PreviewUi, a: PreviewActions) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilterName.entries.forEach { f -> FilterThumb(ui.media, f, ui.edit.filter == f) { a.onFilter(f) } }
    }
}

@Composable
private fun FilterThumb(media: MediaKey, f: FilterName, on: Boolean, onClick: () -> Unit) {
    val c = Pc.colors
    val filter = remember(f) { f.steps().takeIf { it.isNotEmpty() }?.let { ColorFilter.colorMatrix(ColorMatrix(composeForCompose(it))) } }
    Column(
        Modifier.selectable(on, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            LocalMediaPainter.current(media), contentDescription = null, contentScale = ContentScale.Crop, colorFilter = filter,
            modifier = Modifier.size(52.dp, 68.dp)
                // `outline: 2px` con `outline-offset: 2px`: el trazo va de 2 a 4 dp por fuera, sin ocupar sitio.
                .drawBehind {
                    if (on) {
                        val d = 3.dp.toPx()
                        drawRoundRect(c.acc, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), CornerRadius(15.dp.toPx()), style = Stroke(2.dp.toPx()))
                    }
                }
                .clip(RoundedCornerShape(12.dp)),
        )
        BasicText(f.label, style = sg(12f, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.ink else c.ink2))
    }
}

/** Desenfoque de 0 a 24 px y atenuado de 0 a 60 %. */
@Composable
private fun BlurTool(ui: PreviewUi, a: PreviewActions) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SliderRow(PreviewTool.BLUR.label, ui.edit.blurPx, 0..24, stringResource(R.string.preview_px, ui.edit.blurPx), a.onBlur)
        SliderRow(stringResource(R.string.preview_dim), ui.edit.dimPct, 0..60, stringResource(R.string.preview_pct, ui.edit.dimPct), a.onDim)
    }
}

@Composable
private fun SliderRow(label: String, value: Int, range: IntRange, shown: String, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        BasicText(label, Modifier.width(86.dp), style = sg(14f, FontWeight.Medium, Pc.colors.ink))
        PcSlider(value, range, label, onChange, Modifier.weight(1f))
        BasicText(shown, Modifier.width(44.dp), style = Mono12.copy(textAlign = TextAlign.End))
    }
}
