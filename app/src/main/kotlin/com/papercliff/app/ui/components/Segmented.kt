package com.papercliff.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

/** Prototipo: pista con relleno 3, radio 12, `surf2`; opción de 36 de alto, radio 9, 14 sp peso 500. */
@Composable
fun Segmented(options: List<String>, selected: String, onSelect: (String) -> Unit, icons: List<String>? = null) {
    val c = Pc.colors
    Row(Modifier.fillMaxWidth().background(c.surf2, RoundedCornerShape(12.dp)).padding(3.dp)) {
        options.forEachIndexed { i, label ->
            val on = label == selected
            val shape = RoundedCornerShape(9.dp)
            Row(
                Modifier.weight(1f).height(36.dp)
                    .then(if (on) Modifier.shadow(1.dp, shape) else Modifier)
                    .background(if (on) c.surf else Color.Transparent, shape)
                    .selectable(on, role = Role.RadioButton, onClick = { onSelect(label) }),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fg = if (on) c.ink else c.ink2
                icons?.getOrNull(i)?.let { PcIcon(it, size = 18.sp, color = fg) }
                BasicText(label, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = fg))
            }
        }
    }
}
