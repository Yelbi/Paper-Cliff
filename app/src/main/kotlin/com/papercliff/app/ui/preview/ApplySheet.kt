package com.papercliff.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.components.PcSwitch
import com.papercliff.app.ui.components.PrimaryButton
import com.papercliff.app.ui.create.hairline
import com.papercliff.app.ui.onboarding.bottomPad
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

/**
 * Prototipo: velo `rgba(8,9,11,.5)` sobre la vista previa y hoja `surf` con radio 28 arriba y relleno 10/20/32; «Aplicar
 * en» de 28 sp, tres opciones de 60 con radio, «Añadir también a «…»» de 66 con interruptor y «Aplicar» de 56. Va
 * dentro de la pantalla, como en el prototipo (la pantalla esconde lo de debajo a TalkBack mientras está abierta).
 */
@Composable
internal fun ApplySheet(ui: PreviewUi, a: PreviewActions) {
    val c = Pc.colors
    Column(Modifier.fillMaxSize().background(Color(8, 9, 11).copy(alpha = .5f))) {
        Box(Modifier.weight(1f).fillMaxWidth().clickable(null, null, onClickLabel = stringResource(R.string.create_close), onClick = a.onCloseApply))
        Column(
            Modifier.fillMaxWidth().background(c.surf, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .pointerInput(Unit) {} // un toque en la hoja no la cierra ni llega a la vista previa de debajo
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = bottomPad(32.dp)),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp).background(c.ink.copy(alpha = .2f), RoundedCornerShape(2.dp)))
            BasicText(stringResource(R.string.apply_title), Modifier.padding(top = 18.dp, bottom = 8.dp), style = sg(28f, FontWeight.Medium, c.ink, -.04f))
            Column(Modifier.selectableGroup()) {
                ApplyTarget.entries.forEach { t ->
                    val on = ui.applyTarget == t
                    Row(
                        // 60 más 1 de borde, como el `min-height` de CSS.
                        Modifier.fillMaxWidth().heightIn(min = 61.dp).hairline(c.line).selectable(on, role = Role.RadioButton) { a.onApplyTarget(t) },
                        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PcIcon(t.icon, size = 24.sp, color = c.ink2)
                        BasicText(t.label, Modifier.weight(1f), style = sg(16f, FontWeight.Medium, c.ink))
                        Box(Modifier.size(22.dp).border(2.dp, if (on) c.acc else c.ink2, CircleShape), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(10.dp).background(if (on) c.acc else Color.Transparent, CircleShape))
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 66.dp).alpha(if (ui.keepEnabled) 1f else .4f)
                    .toggleable(ui.keep, enabled = ui.keepEnabled, role = Role.Switch) { a.onToggleKeep() },
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                PcIcon("playlist_add", size = 24.sp, color = c.ink2)
                BasicText(ui.keepLabel, Modifier.weight(1f), style = sg(15f, color = c.ink, lineHeight = 1.35.em))
                PcSwitch(ui.keep, a.onToggleKeep)
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(stringResource(R.string.apply_confirm), a.onApply, textSize = 16.sp)
        }
    }
}
