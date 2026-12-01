package com.papercliff.app.ui.onboarding

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import android.graphics.BlurMaskFilter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import com.papercliff.app.R
import com.papercliff.app.ui.components.PrimaryButton
import com.papercliff.app.ui.theme.Pc
import kotlinx.coroutines.delay

// Imágenes decorativas hasta que la Fase 3 las sustituya por las del catálogo.
private val Cards = listOf(R.drawable.img_1050, R.drawable.img_1022, R.drawable.img_1043, R.drawable.img_1055, R.drawable.img_1041)

/** Tabla `SL` del prototipo por posición (0 = centro): desplazamiento, escala, opacidad, z y opacidad del reloj. */
private class Slot(val x: Float, val scale: Float, val alpha: Float, val z: Float, val clock: Float)

private val Slots = listOf(
    Slot(0f, 1f, 1f, 3f, 1f),
    Slot(150f, .8f, 1f, 2f, 0f),
    Slot(280f, .64f, 0f, 1f, 0f),
    Slot(-280f, .64f, 0f, 1f, 0f),
    Slot(-150f, .8f, 1f, 2f, 0f),
)

private const val ROTATE_MS = 2750L

/** Rota las tarjetas cada 2,75 s. */
@Composable
fun WelcomeRoute(onStart: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(ROTATE_MS); phase++ } }
    WelcomeScreen(phase, onStart)
}

@Composable
fun WelcomeScreen(phase: Int, onStart: () -> Unit) {
    val c = Pc.colors
    // Todo se desplaza si el teléfono es bajo o la letra grande; el hueco sobrante empuja «Empezar» al borde inferior.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(stringResource(R.string.app_name), Modifier.weight(1f), style = sg(18f, FontWeight.SemiBold, c.ink, -.035f))
                StepCounter(stringResource(R.string.step_1))
            }
            Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(448.dp).clipToBounds()) {
                Cards.forEachIndexed { i, img -> WelcomeCard(img, Slots[((i - phase) % 5 + 5) % 5]) }
            }
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) { OnbTitle(stringResource(R.string.welcome_title)) }
            OnbBody(stringResource(R.string.welcome_body), Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = bottomPad(36.dp))) {
                PrimaryButton(stringResource(R.string.welcome_cta), onStart, icon = "arrow_forward")
            }
        }
    }
}

@Composable
private fun WelcomeCard(image: Int, slot: Slot) {
    val move = tween<Float>(900, easing = CubicBezierEasing(.2f, .75f, .2f, 1f))
    val fade = tween<Float>(900, easing = CubicBezierEasing(.25f, .1f, .25f, 1f))
    val x by animateFloatAsState(slot.x, move, label = "x")
    val scale by animateFloatAsState(slot.scale, move, label = "scale")
    val alpha by animateFloatAsState(slot.alpha, fade, label = "alpha")
    val clock by animateFloatAsState(slot.clock, tween(600), label = "clock")
    Box(
        Modifier.offset(106.dp, 12.dp).size(200.dp, 424.dp).zIndex(slot.z)
            .graphicsLayer { translationX = x.dp.toPx(); scaleX = scale; scaleY = scale; this.alpha = alpha }
            .drawBehind { drawCardShadow() }
            .clip(RoundedCornerShape(26.dp)).background(Pc.colors.surf2),
    ) {
        Image(painterResource(image), contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .25f), .35f to Color.Transparent)))
        Column(Modifier.fillMaxWidth().padding(top = 44.dp).alpha(clock), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(stringResource(R.string.welcome_date), style = sg(11f, FontWeight.Medium, Color.White))
            BasicText(stringResource(R.string.welcome_time), Modifier.padding(top = 2.dp), style = sg(54f, FontWeight.Normal, Color.White, -.05f, 1.em))
        }
    }
}

/** `box-shadow: 0 26px 50px -26px rgba(0,0,0,.5)`: rectángulo recogido 26 por lado, desplazado 26 y con sigma 25. */
private fun DrawScope.drawCardShadow() {
    val inset = 26.dp.toPx()
    val paint = android.graphics.Paint().apply {
        color = Color.Black.copy(alpha = .5f).toArgb()
        maskFilter = BlurMaskFilter(43.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
    }
    drawIntoCanvas { it.nativeCanvas.drawRect(inset, inset * 2, size.width - inset, size.height, paint) }
}
