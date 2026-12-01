package com.papercliff.app.ui.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Target
import com.papercliff.app.ui.components.MediaImage
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon

@Composable
internal fun Step3Target(ui: CreateUi, a: CreateActions, homeCover: MediaKey?) {
    val c = Pc.colors
    // El fondo nuevo que se verá en la miniatura es la primera foto elegida.
    val fresh = ui.selection.firstOrNull() ?: ui.grid.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Targets.chunked(2).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { t ->
                        val (lock, home) = when (t) {
                            Target.BOTH -> fresh to fresh
                            Target.LOCK_ONLY -> fresh to null
                            Target.HOME_ONLY -> null to fresh
                            Target.DISTINCT -> fresh to homeCover
                        }
                        val desc = if (t == Target.DISTINCT) ui.homeCarouselName?.let { String.format(t.desc, it) } ?: Target.LOCK_ONLY.desc else t.desc
                        TargetCard(t, desc, ui.target == t, lock, home, { a.onTarget(t) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val label = stringResource(R.string.create_name)
            MonoLabel(label)
            BasicTextField(
                ui.name, a.onName, Modifier.fillMaxWidth().height(54.dp).semantics { contentDescription = label },
                singleLine = true,
                textStyle = sg(17f, FontWeight.Medium, c.ink),
                cursorBrush = SolidColor(c.ink),
                decorationBox = { inner ->
                    Box(
                        Modifier.fillMaxSize().background(c.surf, RoundedCornerShape(14.dp)).border(1.dp, c.lineStrong, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) { inner() }
                },
            )
        }
        SwitchRow(stringResource(R.string.create_blur), stringResource(R.string.create_blur_desc), ui.blurOnHome, a.onBlur)
        BasicText(
            ui.summary,
            Modifier.fillMaxWidth().background(c.surf2, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, lineHeight = 1.5.em, color = c.ink2),
        )
    }
}

private val Targets = listOf(Target.BOTH, Target.LOCK_ONLY, Target.HOME_ONLY, Target.DISTINCT)

@Composable
private fun TargetCard(t: Target, desc: String, on: Boolean, lock: MediaKey?, home: MediaKey?, onClick: () -> Unit, modifier: Modifier) {
    val c = Pc.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(if (on) c.surf else Color.Transparent)
            .border(1.5.dp, if (on) c.ink else c.line, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.height(78.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Thumb("lock", lock)
            Thumb("home", home)
        }
        Column {
            BasicText(t.label, style = sg(15f, FontWeight.SemiBold, c.ink, lineHeight = 1.2.em))
            BasicText(desc, Modifier.padding(top = 4.dp), style = sg(12.5f, color = c.ink2, lineHeight = 1.35.em))
        }
    }
}

/** Miniatura de pantalla de 36×78 con borde discontinuo; el icono va abajo, blanco si hay foto. */
@Composable
private fun Thumb(icon: String, media: MediaKey?) {
    val c = Pc.colors
    val dash = c.lineDashed
    Box(
        Modifier.width(36.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp))
            .drawWithContent {
                drawContent()
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    dash, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.5.dp.toPx(), 3.dp.toPx()))),
                )
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        media?.let { MediaImage(it, Modifier.fillMaxSize()) }
        PcIcon(icon, size = 14.sp, color = if (media != null) Color.White else c.ink2, modifier = Modifier.padding(bottom = 4.dp))
    }
}
