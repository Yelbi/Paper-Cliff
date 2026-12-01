package com.papercliff.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.ui.components.MediaImage
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

/** Prototipo: título «En bloqueo/inicio» con «Editar», la tarjeta del carrusel y sus tres disparadores. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CarouselCard(ui: HomeUiState, a: HomeActions) {
    val c = Pc.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(ui.cardTitle, Modifier.weight(1f), style = sg(20f, FontWeight.SemiBold, c.ink, -.025f))
            // Área táctil de 48 dp con el texto del tamaño del prototipo.
            Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = a.onEdit).padding(start = 12.dp), contentAlignment = Alignment.CenterEnd) {
                BasicText(stringResource(R.string.home_edit), style = sg(14f, FontWeight.SemiBold, c.accInk))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surf).border(1.dp, c.line, RoundedCornerShape(18.dp))
                .clickable(role = Role.Button, onClick = a.onEdit).padding(start = 12.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            // De atrás adelante: «después», «siguiente» y el actual encima, cada uno 16 a la derecha y 4 más arriba.
            Box(Modifier.size(width = 66.dp, height = 58.dp)) {
                listOf(ui.after, ui.next, ui.hero).forEachIndexed { j, m ->
                    if (m != null) Box(
                        Modifier.offset(x = (j * 16).dp, y = (8 - j * 4).dp).size(width = 34.dp, height = 50.dp)
                            .background(c.surf, RoundedCornerShape(8.dp)).padding(2.dp).clip(RoundedCornerShape(6.dp)),
                    ) { MediaImage(m, Modifier.fillMaxSize()) }
                }
            }
            Column(Modifier.weight(1f)) {
                BasicText(ui.carouselName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = sg(16f, FontWeight.SemiBold, c.ink))
                BasicText(ui.carouselMeta, Modifier.padding(top = 3.dp), style = sg(13f, color = c.ink2))
            }
            PcIcon("chevron_right", size = 22.sp, color = c.ink2)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TriggerChip("lock_open", R.string.trigger_unlock, ui.chips.unlock) { a.onToggleTrigger(TriggerKind.UNLOCK) }
            TriggerChip("touch_app", R.string.trigger_double_tap, ui.chips.doubleTap) { a.onToggleTrigger(TriggerKind.DOUBLE_TAP) }
            TriggerChip("bolt", R.string.trigger_charge, ui.chips.charge) { a.onToggleTrigger(TriggerKind.CHARGE) }
        }
    }
}

@Composable
private fun TriggerChip(icon: String, label: Int, on: Boolean, onToggle: () -> Unit) {
    val c = Pc.colors
    val shape = RoundedCornerShape(18.dp)
    val fg = if (on) c.accInk else c.ink2
    // Área táctil de 48 dp; el chip visual sigue siendo de 36.
    Box(Modifier.heightIn(min = 48.dp).toggleable(on, role = Role.Switch, onValueChange = { onToggle() }), contentAlignment = Alignment.Center) {
        Row(
            Modifier.height(36.dp).clip(shape).background(if (on) c.accSoft else Color.Transparent)
                .border(1.dp, if (on) Color.Transparent else c.line, shape)
                .padding(start = 10.dp, end = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            PcIcon(icon, size = 18.sp, color = fg)
            BasicText(stringResource(label), style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = fg))
        }
    }
}
