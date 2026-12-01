package com.papercliff.app.engine

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.render.visibleSourceRect
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BitmapLoaderTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * Una foto de 48 MP no se decodifica entera: solo la parte visible, al tamaño de la pantalla. Es apaisada en una
     * pantalla vertical, el caso que antes quedaba ampliado ×1,8.
     */
    @Test fun huge_isDecodedAtTargetSize() = runBlocking {
        val file = File(ctx.cacheDir, "huge.jpg")
        try {
            // RGB_565 para no reservar 192 MB solo para escribir la prueba.
            val big = Bitmap.createBitmap(8000, 6000, Bitmap.Config.RGB_565).apply { eraseColor(0xFF3366E6.toInt()) }
            file.outputStream().use { big.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            big.recycle()
            val b = BitmapLoader(ctx).load(MediaKey(Uri.fromFile(file).toString()), W, H, ::centered)!!
            val short = minOf(b.width, b.height)
            assertTrue("lado corto $short (${b.width}×${b.height})", short in 1220..2440)
            // Cubre la pantalla en las dos medidas, sin pasarse más de 1 px: no hay que ampliarla al dibujar.
            assertTrue("${b.width}×${b.height} no es ${W}×$H", b.width - W in 0..1 && b.height - H in 0..1)
        } finally {
            file.delete()
        }
    }

    @Test fun missing_isNull() = runBlocking {
        val gone = Uri.fromFile(File(ctx.cacheDir, "no-existe.jpg")).toString()
        assertNull(BitmapLoader(ctx).load(MediaKey(gone), W, H, ::centered))
    }

    private fun centered(imageW: Int, imageH: Int) = visibleSourceRect(imageW, imageH, W, H, 100, 50f, 50f, false)

    private companion object {
        const val W = 1220
        const val H = 2712
    }
}
