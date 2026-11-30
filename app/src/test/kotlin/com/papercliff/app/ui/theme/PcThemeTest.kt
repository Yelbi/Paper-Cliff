package com.papercliff.app.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PcThemeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun colors_matchPrototype() {
        assertEquals(Color(0xFF17181C), LightPcColors.ink); assertEquals(Color(0xFFF1F0EC), DarkPcColors.ink)
        assertEquals(Color(0xFF3366E6), LightPcColors.acc); assertEquals(Color(0xFF5B8CFF), DarkPcColors.acc)
        assertEquals(Color(0xFFF6F5F1), LightPcColors.bg); assertEquals(Color(0xFF111215), DarkPcColors.bg)
        assertEquals(Color(23, 24, 28).copy(alpha = .12f), LightPcColors.line)
    }

    @Test fun icon_isOneGlyph_notText() {   // si la ligadura falla, "skip_next" ocupa ~9 letras de ancho
        compose.setContent { PcIcon("skip_next", size = 24.sp, modifier = Modifier.testTag("i")) }
        val w = compose.onNodeWithTag("i").getUnclippedBoundsInRoot().width
        assertTrue("ancho $w", w in 22.dp..26.dp)
    }

    @Test fun icon_filledDiffersFromOutlined() {
        compose.setContent {
            Column {
                PcIcon("check_circle", size = 24.sp, filled = false, modifier = Modifier.testTag("o"))
                PcIcon("check_circle", size = 24.sp, filled = true, modifier = Modifier.testTag("f"))
            }
        }
        for (t in listOf("o", "f")) {
            val w = compose.onNodeWithTag(t).getUnclippedBoundsInRoot().width
            assertTrue("ancho $t $w", w in 22.dp..26.dp)
        }
        fun pixels(tag: String): IntArray {
            val img = compose.onNodeWithTag(tag).captureToImage()
            val m = img.toPixelMap()
            return IntArray(m.width * m.height) { m.buffer[it] }
        }
        val po = pixels("o")
        val pf = pixels("f")
        assertFalse("relleno igual al contorno", pixels("o").contentEquals(pixels("f")))
    }
}
