package com.papercliff.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.papercliff.app.ui.theme.Pc

/** Prototipo: pista 46×28 (acc/off), pomo blanco de 22 en x = 21 o 3, transición de 200 ms. */
@Composable
fun PcSwitch(checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val c = Pc.colors
    val x = animateDpAsState(if (checked) 21.dp else 3.dp, tween(200), label = "pomo")
    Box(
        modifier
            .toggleable(checked, role = Role.Switch, onValueChange = { onToggle() })
            .size(46.dp, 28.dp)
            .background(if (checked) c.acc else c.off, RoundedCornerShape(14.dp)),
    ) {
        Box(
            Modifier.offset(x.value, 3.dp).size(22.dp)
                .shadow(1.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}
