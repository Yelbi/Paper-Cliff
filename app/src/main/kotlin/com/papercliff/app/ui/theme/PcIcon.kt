package com.papercliff.app.ui.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R

// Dos instancias estáticas (opsz 24, wght 300, GRAD 0) pedidas con FILL fijo 0 y 1.
private val SymbolsOutline = FontFamily(Font(R.font.material_symbols_rounded))
private val SymbolsFilled = FontFamily(Font(R.font.material_symbols_rounded_filled))

/** Icono Material Symbols Rounded: el nombre se dibuja con ligaduras. */
@Composable
fun PcIcon(
    name: String,
    size: TextUnit = 24.sp,
    filled: Boolean = false,
    color: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    // Sin descripciÃ³n el icono es decorativo y TalkBack no debe leer el nombre de la ligadura.
    BasicText(
        text = name,
        modifier = modifier.then(
            if (contentDescription == null) Modifier.clearAndSetSemantics {}
            else Modifier.semantics { this.contentDescription = contentDescription },
        ),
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
