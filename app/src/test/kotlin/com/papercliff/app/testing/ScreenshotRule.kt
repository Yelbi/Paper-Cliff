package com.papercliff.app.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.papercliff.app.ui.theme.PaperCliffTheme
import com.papercliff.app.ui.theme.Pc
import com.papercliff.app.ui.theme.ThemeMode
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Dibuja [content] como en la app (tema según el sufijo `-oscuro` del nombre, [top] de barra de estado: 0 para una
 * pantalla que llega hasta arriba), lo captura en `build/capturas/<name>.png` y lo compara con
 * `design/referencia/capturas/<name>.png`. Gradle corre desde `app/`.
 */
fun ComposeContentTestRule.matches(name: String, top: Dp = 36.dp, content: @Composable () -> Unit) {
    setContent {
        PaperCliffTheme(if (name.endsWith("-oscuro")) ThemeMode.DARK else ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().background(Pc.colors.bg).padding(top = top)) { content() }
        }
    }
    waitForIdle()
    val actual = File("build/capturas/$name.png").also { it.absoluteFile.parentFile?.mkdirs() }
    ImageIO.write(onRoot().captureToImage().asAndroidBitmap().toBufferedImage(), "png", actual)
    ReferenceCompare.assertMatches(actual, File("../design/referencia/capturas/$name.png"), diffOut = File("build/capturas/$name-diff.png"))
}

private fun android.graphics.Bitmap.toBufferedImage(): BufferedImage {
    val px = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    return BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also { it.setRGB(0, 0, width, height, px, 0, width) }
}
