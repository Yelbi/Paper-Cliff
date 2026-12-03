package com.papercliff.app

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.share.ImportActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    private fun shared() = Intent().putStringArrayListExtra(ImportActivity.EXTRA_IMPORTED, arrayListOf("file:///a.jpg"))

    /** Lo compartido se abre una vez: al volver desde Recientes, Android repite el intent viejo con LAUNCHED_FROM_HISTORY. */
    @Test fun importedKeys_notAgainFromRecents() {
        assertEquals(listOf(MediaKey("file:///a.jpg")), importedKeys(shared()))
        assertNull(importedKeys(shared().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
    }
}
