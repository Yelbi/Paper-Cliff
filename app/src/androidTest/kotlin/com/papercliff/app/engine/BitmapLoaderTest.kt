package com.papercliff.app.engine

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BitmapLoaderTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    /** Una foto de 48 MP no se decodifica entera: su lado corto queda entre el de la pantalla y el doble. */
    @Test fun huge_isDecodedAtTargetSize() = runBlocking {
        val file = File(ctx.cacheDir, "huge.jpg")
        try {
            // RGB_565 para no reservar 192 MB solo para escribir la prueba.
            val big = Bitmap.createBitmap(8000, 6000, Bitmap.Config.RGB_565).apply { eraseColor(0xFF3366E6.toInt()) }
            file.outputStream().use { big.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            big.recycle()
            val b = BitmapLoader(ctx).load(MediaKey(Uri.fromFile(file).toString()), 1220, 2712)!!
            val short = minOf(b.width, b.height)
            assertTrue("lado corto $short (${b.width}×${b.height})", short in 1220..2440)
        } finally {
            file.delete()
        }
    }

    @Test fun missing_isNull() = runBlocking {
        val gone = Uri.fromFile(File(ctx.cacheDir, "no-existe.jpg")).toString()
        assertNull(BitmapLoader(ctx).load(MediaKey(gone), 1220, 2712))
    }
}
