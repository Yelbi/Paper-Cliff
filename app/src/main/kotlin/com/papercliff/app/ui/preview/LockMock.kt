package com.papercliff.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.ui.home.fixedLine
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.PcIcon

/**
 * Prototipo: fecha de 15 sp y hora de 118 sp a 224 de la parte de arriba (188 bajo sus 36 de barra de estado) y, con
 * la hoja plegada, linterna y cámara a 132 del borde inferior. [bottom] es el margen inferior de la hoja (30 en el
 * prototipo, o el de la barra de navegación).
 */
@Composable
internal fun LockMock(mock: PreviewMock, collapsed: Boolean, bottom: Dp) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(top = 188.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(mock.lockDate, style = sg(15f, FontWeight.Medium, Color.White, .01f))
            // Al centrar, Chrome cuenta el espaciado negativo tras la última cifra y Android no: medio espaciado a la derecha.
            BasicText(
                mock.lockTime, Modifier.padding(top = 4.dp).offset(x = (118 * .06f / 2).dp).fixedLine(118.sp),
                style = sg(118f, FontWeight.Normal, Color.White, -.06f),
            )
        }
        if (collapsed) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 28.dp, end = 28.dp, bottom = bottom + 102.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("flashlight_on", "photo_camera").forEach {
                    Box(Modifier.size(52.dp).background(Color.Black.copy(alpha = .3f), CircleShape), contentAlignment = Alignment.Center) {
                        PcIcon(it, size = 24.sp, color = Color.White)
                    }
                }
            }
        }
    }
}
