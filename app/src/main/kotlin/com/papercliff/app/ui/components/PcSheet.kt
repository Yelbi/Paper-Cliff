package com.papercliff.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.papercliff.app.ui.theme.Pc

/** Prototipo: velo `rgba(8,9,11,.48)`, hoja `surf` con radio 28 arriba, relleno 10/20/34 y asa de 36×4. */
@Composable
fun PcSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Pc.colors
    val bottom = maxOf(34.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color(0x7A08090B))) {
            Box(Modifier.weight(1f).fillMaxWidth().clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss))
            Column(
                Modifier.fillMaxWidth().background(c.surf, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = bottom),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp).background(c.ink.copy(alpha = .2f), RoundedCornerShape(2.dp)))
                content()
            }
        }
    }
}
