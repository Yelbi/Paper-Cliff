package com.papercliff.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.home.fixedLine
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

/** Prototipo: tarjeta de relleno 18, radio 22, `surf` con borde `line`; cifra de 54 sp, 24 barras de 56 de alto y sus horas. */
@Composable
internal fun BatteryCard(ui: SettingsUi) {
    val c = Pc.colors
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).fillMaxWidth()
            .background(c.surf, RoundedCornerShape(22.dp)).border(1.dp, c.line, RoundedCornerShape(22.dp)).padding(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MonoLabel(stringResource(R.string.settings_battery_kicker))
            if (ui.saver) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PcIcon("eco", size = 16.sp, filled = true, color = c.accInk)
                    BasicText(stringResource(R.string.settings_saver_on), style = sg(12.5f, FontWeight.SemiBold, c.accInk))
                }
            }
        }
        // `align-items: baseline` del prototipo: la cifra va en una caja de línea fija (Compose no encoge la línea) y la
        // primera línea del texto cae en su base (45,7 de la parte de arriba de la caja, 13,8 la del texto). Chrome mide la
        // cifra unos 4 dp más ancha que Compose: los 3 dp de `end` hacen que, como en la captura, el texto parta en tres líneas.
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText(ui.dayPct, Modifier.fixedLine(54.sp), softWrap = false, style = sg(54f, FontWeight.Medium, c.ink, -.055f))
            BasicText(
                stringResource(R.string.settings_of_day) + "\n" + ui.screenLine, Modifier.weight(1f, fill = false).padding(top = 32.dp, end = 3.dp),
                style = sg(13.5f, color = c.ink2, lineHeight = 1.35.em),
            )
        }
        Row(Modifier.padding(top = 18.dp).fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            ui.bars.forEach { b ->
                Box(Modifier.weight(1f).height(b.heightDp.dp).background(if (b.current) c.acc else c.barIdle, RoundedCornerShape(2.dp)))
            }
        }
        Row(Modifier.padding(top = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val mono = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.5.sp, color = c.ink2)
            ui.hourLabels.forEach { BasicText(it, style = mono) }
        }
    }
}
