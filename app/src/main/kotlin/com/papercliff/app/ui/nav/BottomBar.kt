package com.papercliff.app.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

private data class Tab(val route: Route, val icon: String, val label: Int)

private val Tabs = listOf(
    Tab(Route.Home, "home", R.string.tab_home),
    Tab(Route.Explore, "explore", R.string.tab_explore),
    Tab(Route.Schedule, "schedule", R.string.tab_schedule),
    Tab(Route.Settings, "settings", R.string.tab_settings),
)

/** Prototipo: alto 86, relleno 8/10/24 (24 pasa a `max(24, inset)`), fondo bg al 94 %, borde superior `line`. */
@Composable
fun BottomBar(current: Route, onTab: (Route) -> Unit) {
    val c = Pc.colors
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // shortcut: sin desenfoque real del fondo (Compose no lo ofrece); queda bg al 94 %, suficiente para la barra.
    Column(Modifier.fillMaxWidth().background(c.bg.copy(alpha = .94f))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        // 85 + el borde de 1 = 86; heightIn deja crecer la barra si el inset de navegación es grande.
        Row(Modifier.fillMaxWidth().heightIn(min = 85.dp).padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = maxOf(24.dp, inset))) {
            Tabs.forEach { t ->
                val on = t.route == current
                val label = stringResource(t.label)
                Column(
                    Modifier.weight(1f)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onTab(t.route) }
                        .semantics(mergeDescendants = true) { selected = on },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier.width(60.dp).height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.accSoft else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { PcIcon(t.icon, size = 22.sp, filled = on, color = if (on) c.accInk else c.ink2) }
                    BasicText(label, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) c.ink else c.ink2))
                }
            }
        }
    }
}
