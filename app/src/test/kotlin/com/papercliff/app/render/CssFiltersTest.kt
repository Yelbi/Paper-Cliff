package com.papercliff.app.render

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.FilterName
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class) // Robolectric: org.json funciona de verdad
class CssFiltersTest {
    private fun rgb(r: Int, g: Int, b: Int) = floatArrayOf(r / 255f, g / 255f, b / 255f)
    private fun out(f: FloatArray) = f.map { (it * 255).roundToInt() }

    @Test fun grayscale_red() {
        assertEquals(listOf(54, 54, 54), out(applySteps(rgb(255, 0, 0), listOf(CssFn.Grayscale(1f).matrix()))))
    }

    @Test fun sepia_white() {
        assertEquals(listOf(255, 255, 239), out(applySteps(rgb(255, 255, 255), listOf(CssFn.Sepia(1f).matrix()))))
    }

    @Test fun original_isIdentity() {
        assertEquals(listOf(10, 20, 30), out(applySteps(rgb(10, 20, 30), FilterName.ORIGINAL.steps())))
    }

    @Test fun allFilters_matchChrome_within2() {
        val ref = JSONObject(javaClass.getResource("/filtros-chrome.json")!!.readText(Charsets.UTF_8))
        for (f in FilterName.entries - FilterName.ORIGINAL) for (hex in ref.getJSONObject(f.label).keys()) {
            val c = hex.removePrefix("#").toInt(16)
            val got = out(applySteps(rgb(c shr 16 and 255, c shr 8 and 255, c and 255), f.steps()))
            val exp = ref.getJSONObject(f.label).getJSONArray(hex)
            for (i in 0..2) assertTrue("${f.label} $hex canal $i: ${got[i]} vs ${exp.getInt(i)}", abs(got[i] - exp.getInt(i)) <= 2)
        }
    }
}
