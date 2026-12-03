package com.papercliff.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.papercliff.app.R
import com.papercliff.app.ui.home.fixedLine
import com.papercliff.app.ui.onboarding.sg
import com.papercliff.app.ui.theme.MonoLabel
import com.papercliff.app.ui.theme.PcIcon

/**
 * Prototipo, bajo sus 36 de barra de estado: tarjeta de cristal de 156 a 68 (sin el desenfoque de lo de detrás, que
 * Compose no hace), 8 iconos a 256 y, con la hoja plegada, el *dock* a 196 y la barra de búsqueda a 130 del borde
 * inferior. [bottom] es el margen inferior de la hoja.
 */
@Composable
internal fun HomeMock(mock: PreviewMock, collapsed: Boolean, bottom: Dp) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 68.dp).fillMaxWidth().height(156.dp)
                .background(Color(15, 16, 20).copy(alpha = .4f), RoundedCornerShape(28.dp)).padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MonoLabel(stringResource(R.string.app_name), size = 10.5.sp, color = Color.White)
                BasicText(mock.carouselName, Modifier.alpha(.85f), style = sg(12f, color = Color.White))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    BasicText(stringResource(R.string.preview_next_in), Modifier.alpha(.88f), style = sg(13f, color = Color.White))
                    BasicText(
                        mock.countdown, Modifier.padding(top = 4.dp).fixedLine(46.sp),
                        style = sg(46f, FontWeight.Medium, Color.White, -.05f).copy(fontFeatureSettings = "tnum"),
                    )
                }
                Box(Modifier.size(52.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    PcIcon("skip_next", size = 26.sp, filled = true, color = Color(0xFF17181C))
                }
            }
        }
        Column(Modifier.padding(start = 30.dp, end = 30.dp, top = 256.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            repeat(2) { Icons(Color.White.copy(alpha = .26f)) }
        }
        if (collapsed) {
            Box(Modifier.align(Alignment.BottomCenter).padding(start = 30.dp, end = 30.dp, bottom = bottom + 166.dp)) {
                Icons(Color.White.copy(alpha = .34f))
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(start = 24.dp, end = 24.dp, bottom = bottom + 100.dp)
                    .fillMaxWidth().height(52.dp).background(Color.White.copy(alpha = .3f), RoundedCornerShape(26.dp)),
            )
        }
    }
}

@Composable
private fun Icons(color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(34.dp)) {
        repeat(4) { Box(Modifier.weight(1f).aspectRatio(1f).background(color, RoundedCornerShape(18.dp))) }
    }
}
