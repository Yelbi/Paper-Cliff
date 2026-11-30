package com.papercliff.app.ui.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R

private fun symbols(fill: Int) = FontFamily(
    Font(
        R.font.material_symbols_rounded,
        variationSettings = FontVariation.Settings(
            FontVariation.Setting("opsz", 24f),
            FontVariation.weight(300),
            FontVariation.Setting("GRAD", 0f),
            FontVariation.Setting("FILL", fill.toFloat()),
        ),
    ),
)

private val SymbolsOutline = symbols(0)
private val SymbolsFilled = symbols(1)

/** Icono Material Symbols Rounded: el nombre se dibuja con ligaduras. */
@Composable
fun PcIcon(
    name: String,
    size: TextUnit = 24.sp,
    filled: Boolean = false,
    color: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = name,
        modifier = modifier,
        softWrap = false,
        style = TextStyle(
            fontFamily = if (filled) SymbolsFilled else SymbolsOutline,
            fontSize = size,
            lineHeight = 1.em,
            color = color,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
        ),
    )
}
