package com.papercliff.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

enum class ChipStyle { Ink, Accent }

/**
 * Prototipo: 36 de alto (38 en los intervalos, con [height]), relleno 14, radio 18, 14 sp peso 500. `Ink` seleccionado = fondo `ink` y texto `bg`;
 * `Accent` (no existe en el prototipo) = fondo `acc` y texto `onAcc`. `stretch` ocupa todo el ancho que le den (los chips de igual ancho de Ajustes). `trailing` es el contador en mono 11 sp al 70 %.
 */
@Composable
fun PcChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    style: ChipStyle = ChipStyle.Ink,
    icon: String? = null,
    trailing: String? = null,
    height: Dp = 36.dp,
    modifier: Modifier = Modifier,
    stretch: Boolean = false,
) {
    val c = Pc.colors
    val fill = if (!selected) Color.Transparent else if (style == ChipStyle.Ink) c.ink else c.acc
    val fg = if (!selected) c.ink else if (style == ChipStyle.Ink) c.bg else c.onAcc
    val shape = RoundedCornerShape(18.dp)
    // Zona táctil de 48 dp alrededor del chip dibujado (36/38 dp): quien lo use compensa el espacio de más.
    Box(modifier.heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(
            Modifier.then(if (stretch) Modifier.fillMaxWidth() else Modifier).height(height).clip(shape).background(fill)
                .border(BorderStroke(1.dp, if (selected) fill else c.line), shape)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { PcIcon(it, size = 18.sp, color = fg) }
            BasicText(label, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = fg))
            trailing?.let { BasicText(it, Modifier.alpha(.7f), style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, color = fg)) }
        }
    }
}
