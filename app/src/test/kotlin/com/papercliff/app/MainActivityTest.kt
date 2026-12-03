package com.papercliff.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.share.ImportActivity
import com.papercliff.app.share.ImportCopier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val copier = ImportCopier(ctx)

    /** Una copia de `ImportCopier`, como las que manda `ImportActivity`. */
    private fun copy(name: String) = Uri.fromFile(File(File(ctx.filesDir, "imported"), name)).toString()

    private fun shared(vararg keys: String) = Intent().putStringArrayListExtra(ImportActivity.EXTRA_IMPORTED, arrayListOf(*keys))

    /** Lo compartido se abre una vez: al volver desde Recientes, Android repite el intent viejo con LAUNCHED_FROM_HISTORY. */
    @Test fun importedKeys_notAgainFromRecents() {
        assertEquals(listOf(MediaKey(copy("a.jpg"))), importedKeys(shared(copy("a.jpg")), copier))
        assertNull(importedKeys(shared(copy("a.jpg")).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY), copier))
    }

    // MainActivity es exportada: otra app puede mandar cualquier clave. Solo valen las copias de filesDir/imported/.
    @Test fun importedKeys_onlyOwnCopies() {
        val foreign = arrayOf(
            "content://media/external/images/media/7",
            "file:///sdcard/Pictures/a.jpg",
            copy("../../databases/paper-cliff.db"),
            "demo:1049",
            "file://",
        )
        assertNull(importedKeys(shared(*foreign), copier))
        assertEquals(listOf(MediaKey(copy("b.png"))), importedKeys(shared(*foreign, copy("b.png")), copier))
    }
}
