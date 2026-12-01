package com.papercliff.app.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.core.intervalBig
import com.papercliff.app.core.intervalLabel
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Transition
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.ui.components.PcChip
import com.papercliff.app.ui.components.Segmented
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc

private val Presets = listOf(1, 5, 10, 15, 30, 60, 360, 1440)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Step2Rhythm(ui: CreateUi, a: CreateActions) {
    val c = Pc.colors
    val r = ui.rhythm
    Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
        // La última fila de chips trae 5 dp de zona táctil de más: se recortan del alto para que el espacio de abajo siga siendo 28.
        Column(Modifier.layout { m, cs ->
            val p = m.measure(cs)
            layout(p.width, p.height - 5.dp.roundToPx()) { p.place(0, 0) }
        }) {
            val (num, unit) = intervalBig(r.intervalMin)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                // `line-height: .85`: la caja se fija en sp (Compose no recorta por debajo de la altura natural).
                BasicText(
                    num,
                    Modifier.layout { m, cs ->
                        val p = m.measure(cs)
                        val h = (.85f * 92.sp.toPx()).toInt()
                        layout(p.width, h) { p.placeRelative(0, (h - p.height) / 2) }
                    },
                    style = sg(92f, FontWeight.Medium, c.ink, -.065f),
                )
                BasicText(unit, style = sg(22f, FontWeight.Medium, c.ink2))
            }
            // Cada chip mide 48 de zona táctil por 38 dibujados: 5 dp menos arriba y -2 dp entre filas.
            FlowRow(Modifier.padding(top = 15.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Presets.forEach { m -> PcChip(intervalLabel(m), r.intervalMin == m, { a.onInterval(m) }, height = 38.dp) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel(stringResource(R.string.create_order))
            Segmented(Order.entries.map { it.label }, r.order.label, { l -> a.onOrder(Order.entries.first { it.label == l }) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MonoLabel(stringResource(R.string.create_transition))
            Segmented(Transition.entries.map { it.label }, r.transition.label, { l -> a.onTransition(Transition.entries.first { it.label == l }) })
        }
        Column {
            MonoLabel(stringResource(R.string.create_also_changes), modifier = Modifier.padding(bottom = 4.dp))
            val t = r.triggers
            SwitchRow(stringResource(R.string.trigger_unlock), stringResource(R.string.create_trig_unlock_desc), t.unlock, { a.onTrigger(TriggerKind.UNLOCK) }, icon = "lock_open")
            SwitchRow(stringResource(R.string.trigger_double_tap), stringResource(R.string.create_trig_double_tap_desc), t.doubleTap, { a.onTrigger(TriggerKind.DOUBLE_TAP) }, icon = "touch_app")
            SwitchRow(stringResource(R.string.create_trig_charge), stringResource(R.string.create_trig_charge_desc), t.charge, { a.onTrigger(TriggerKind.CHARGE) }, icon = "bolt")
            SwitchRow(stringResource(R.string.create_trig_wait), stringResource(R.string.create_trig_wait_desc), t.waitScreenOff, { a.onTrigger(TriggerKind.WAIT_SCREEN_OFF) }, icon = "dark_mode")
        }
    }
}
