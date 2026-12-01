package com.papercliff.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.components.MediaImage
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

/** Prototipo: tarjetas de 118 × 168 en una fila que se desplaza, con aro `acc` si el carrusel está puesto, y «Nuevo» al final. */
@Composable
internal fun MyCarousels(ui: HomeUiState, a: HomeActions) {
    val c = Pc.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(stringResource(R.string.home_my_carousels), Modifier.padding(horizontal = 20.dp), style = sg(20f, FontWeight.SemiBold, c.ink, -.025f))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ui.myCarousels.forEach { m ->
                Column(
                    Modifier.width(118.dp).clickable(role = Role.Button) { a.onPickCarousel(m.id) }.semantics(mergeDescendants = true) { selected = m.active },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(168.dp)
                            // Aro de 2 con separación de 2: el trazo se centra a 3 del borde.
                            .drawBehind {
                                if (m.active) drawRoundRect(c.acc, Offset(-3.dp.toPx(), -3.dp.toPx()), Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()), CornerRadius(19.dp.toPx()), Stroke(2.dp.toPx()))
                            }
                            .clip(RoundedCornerShape(16.dp)).background(c.surf2),
                    ) {
                        m.cover?.let { MediaImage(it, Modifier.fillMaxSize()) }
                        m.badge?.let {
                            Box(Modifier.padding(8.dp).background(c.acc, RoundedCornerShape(7.dp)).padding(horizontal = 7.dp, vertical = 4.dp)) {
                                MonoLabel(it, size = 10.sp, trackingEm = .06f, color = c.onAcc)
                            }
                        }
                    }
                    Column {
                        BasicText(m.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = sg(14f, FontWeight.SemiBold, c.ink))
                        BasicText(m.count, Modifier.padding(top = 2.dp), style = sg(12.5f, color = c.ink2))
                    }
                }
            }
            Column(
                Modifier.size(width = 118.dp, height = 168.dp).drawBehind {
                    drawRoundRect(c.lineDashed, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))))
                }.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = a.onCreate),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                PcIcon("add", size = 26.sp, color = c.ink2)
                BasicText(stringResource(R.string.home_new), style = sg(14f, FontWeight.Medium, c.ink2))
            }
        }
    }
}
