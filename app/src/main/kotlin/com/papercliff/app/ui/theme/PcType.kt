package com.papercliff.app.ui.theme

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import java.util.Locale

/** Space Grotesk: una sola fuente variable, pesos 300 a 700. */
val SpaceGrotesk: FontFamily = FontFamily(
    listOf(300, 400, 500, 600, 700).map { w ->
        Font(
            R.font.space_grotesk,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w)),
        )
    },
)

val JetBrainsMono: FontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

/** Etiqueta en JetBrains Mono 500 y mayúsculas. */
@Composable
fun MonoLabel(
    text: String,
    size: TextUnit = 11.sp,
    trackingEm: Float = 0.12f,
    color: Color = Pc.colors.ink2,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text.uppercase(Locale.ROOT),
        modifier = modifier,
        style = TextStyle(
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Medium,
            fontSize = size,
            letterSpacing = trackingEm.em,
            color = color,
        ),
    )
}
