package com.papercliff.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

/** Prototipo: etiqueta mono, cuenta atrás de 60 sp, pausa y «cambiar ahora» de 54, barra de 3 y la línea de ritmo. */
@Composable
internal fun CountdownBlock(ui: HomeUiState, a: HomeActions) {
    val c = Pc.colors
    val paused = ui.live == LiveState.PAUSED
    // En «Al apagar la pantalla» la etiqueta sustituye a los dígitos y no cabe a 60 sp; a 28 puede partirse en dos líneas,
    // y con la caja de una línea (fixedLine) la segunda pisaría la etiqueta de arriba.
    val pending = ui.banner == Banner.PendingScreenOff
    val size = if (pending) 28f else 60f
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                MonoLabel(ui.countdownLabel, trackingEm = .1f)
                Spacer(Modifier.height(8.dp))
                BasicText(
                    ui.countdown, if (pending) Modifier else Modifier.fixedLine(size.sp),
                    style = sg(size, FontWeight.Medium, c.ink, -.05f).copy(fontFeatureSettings = "tnum"),
                )
            }
            Row(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(54.dp).border(1.dp, c.lineStrong, CircleShape).clip(CircleShape)
                        .clickable(onClickLabel = stringResource(if (paused) R.string.home_resume else R.string.home_pause), role = Role.Button, onClick = a.onTogglePause),
                    contentAlignment = Alignment.Center,
                ) { PcIcon(if (paused) "play_arrow" else "pause", size = 26.sp, color = c.ink) }
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(c.ink)
                        .clickable(onClickLabel = stringResource(R.string.home_skip), role = Role.Button, onClick = a.onSkip),
                    contentAlignment = Alignment.Center,
                ) { PcIcon("skip_next", size = 26.sp, filled = true, color = c.bg) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.line)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(ui.progress).background(c.acc, RoundedCornerShape(2.dp)))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val mono = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.5.sp, color = c.ink2)
            BasicText(ui.rhythmLine, style = mono)
            Spacer(Modifier.weight(1f))
            BasicText(ui.dblHint, style = mono)
        }
    }
}
