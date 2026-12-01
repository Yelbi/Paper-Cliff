package com.papercliff.app.ui.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.theme.JetBrainsMono
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.PcIcon
import com.papercliff.app.ui.theme.SpaceGrotesk

/** Estilo de Space Grotesk del prototipo; `line-height: 1` se pide con `lineHeight = 1.em` y recorte central. */
internal fun sg(
    size: Float, weight: FontWeight = FontWeight.Normal, color: Color, trackingEm: Float = 0f, lineHeight: TextUnit = TextUnit.Unspecified,
    lineBreak: LineBreak = LineBreak.Simple,
) = TextStyle(
    fontFamily = SpaceGrotesk, fontSize = size.sp, fontWeight = weight, color = color, letterSpacing = trackingEm.em,
    lineHeight = lineHeight, lineBreak = lineBreak,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    // CSS reparte el interlineado también sobre la primera y la última línea: nada que recortar.
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Título de 40 sp (o [size]): peso 500, -0,05 em, `line-height: 1`, líneas equilibradas (`text-wrap: balance`). */
@Composable
internal fun OnbTitle(text: String, size: Float = 40f) {
    var lines by remember { mutableIntStateOf(1) }
    BasicText(
        text,
        // Compose no recorta la primera línea por debajo de su altura natural: la caja se fuerza a `líneas × 40` y el texto se centra en ella.
        Modifier.layout { m, c ->
            val p = m.measure(c)
            val h = lines * size.sp.roundToPx()
            layout(p.width, h) { p.placeRelative(0, (h - p.height) / 2) }
        },
        onTextLayout = { lines = it.lineCount },
        style = sg(size, FontWeight.Medium, Pc.colors.ink, -.05f, 1.em, LineBreak.Heading),
    )
}

@Composable
internal fun OnbBody(text: String, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = sg(16f, color = Pc.colors.ink2, lineHeight = 1.45.em, lineBreak = LineBreak.Paragraph))

/** «01 / 03»: JetBrains Mono 400, 11 sp, 0,1 em. */
@Composable
internal fun StepCounter(text: String, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, letterSpacing = .1.em, color = Pc.colors.ink2))

/** Botón de volver de 44×44 (el prototipo lo dibuja así; el área táctil ya cumple 44 dp). */
@Composable
internal fun BackButton(onBack: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { PcIcon("arrow_back", size = 24.sp, color = Pc.colors.ink, contentDescription = stringResource(R.string.back)) }
}

/** Relleno inferior de diseño, o el de la barra de navegación si es mayor: estas pantallas no llevan barra inferior. */
@Composable
internal fun bottomPad(design: Dp): Dp = maxOf(design, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())

