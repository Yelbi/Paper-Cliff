package com.papercliff.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

/** Prototipo: 56 de alto, radio 16, fondo `ink` y texto `bg`, 17 sp peso 600 (16 en la vista previa), icono de 22 con separación 8. */
@Composable
fun PrimaryButton(
    text: String, onClick: () -> Unit, enabled: Boolean = true, icon: String? = null, height: Dp = 56.dp, textSize: TextUnit = 17.sp,
) {
    val c = Pc.colors
    Row(
        Modifier.fillMaxWidth().height(height).alpha(if (enabled) 1f else .4f)
            .background(c.ink, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = textSize, fontWeight = FontWeight.SemiBold, color = c.bg))
        icon?.let { PcIcon(it, size = 22.sp, color = c.bg) }
    }
}
