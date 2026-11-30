package com.papercliff.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Tokens de color del prototipo (objeto `C` y estilos), en claro y oscuro. */
@Immutable
data class PcColors(
    val ink: Color,
    val ink2: Color,
    val bg: Color,
    val surf: Color,
    val surf2: Color,
    val line: Color,
    val lineStrong: Color,
    val lineDashed: Color,
    val acc: Color,
    val accSoft: Color,
    val accInk: Color,
    val onAcc: Color,
    val off: Color,
    val barIdle: Color,
)

private val InkLight = Color(23, 24, 28)
private val InkDark = Color(241, 240, 236)

val LightPcColors = PcColors(
    ink = Color(0xFF17181C),
    ink2 = Color(0xFF5E6068),
    bg = Color(0xFFF6F5F1),
    surf = Color(0xFFFFFFFF),
    surf2 = Color(0xFFECEBE5),
    line = InkLight.copy(alpha = .12f),
    lineStrong = InkLight.copy(alpha = .16f),
    lineDashed = InkLight.copy(alpha = .25f),
    acc = Color(0xFF3366E6),
    accSoft = Color(0xFFE4EBFD),
    accInk = Color(0xFF2449B8),
    onAcc = Color(0xFFFFFFFF),
    off = Color(0xFFD6D5CF),
    barIdle = Color(0xFFC9C8C2),
)

val DarkPcColors = PcColors(
    ink = Color(0xFFF1F0EC),
    ink2 = Color(0xFFA3A5AD),
    bg = Color(0xFF111215),
    surf = Color(0xFF1A1B1F),
    surf2 = Color(0xFF25262B),
    line = InkDark.copy(alpha = .14f),
    lineStrong = InkDark.copy(alpha = .18f),
    lineDashed = InkDark.copy(alpha = .25f),
    acc = Color(0xFF5B8CFF),
    accSoft = Color(0xFF1E2742),
    accInk = Color(0xFF8FB0FF),
    onAcc = Color(0xFF0A0F1F),
    off = Color(0xFF3A3B41),
    barIdle = Color(0xFF45464C),
)
