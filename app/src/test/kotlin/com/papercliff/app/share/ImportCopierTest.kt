package com.papercliff.app.share

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import java.io.File
import java.net.URI

@RunWith(AndroidJUnit4::class)
class ImportCopierTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = ctx.contentResolver
    private val copier = ImportCopier(ctx)

    /** La app que comparte: sirve archivos de la caché con el tipo que dice su extensión. */
    class SharedFiles : ContentProvider() {
        override fun onCreate() = true
        override fun getType(uri: Uri) = if (uri.lastPathSegment!!.endsWith(".png")) "image/png" else "application/pdf"
        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
            ParcelFileDescriptor.open(File(context!!.cacheDir, uri.lastPathSegment!!), ParcelFileDescriptor.MODE_READ_ONLY)
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    }

    @Before fun setUp() { Robolectric.setupContentProvider(SharedFiles::class.java, "shared.test") }

    private fun shared(name: String, bytes: ByteArray): Uri {
        File(ctx.cacheDir, name).writeBytes(bytes)
        return Uri.parse("content://shared.test/$name")
    }

    @Test fun copiesImage() = runTest {
        val out = copier.copy(listOf(shared("foto.png", byteArrayOf(1, 2, 3))), resolver)
        val file = File(URI(out.single().value))
        assertTrue(file.exists())
        assertArrayEquals(byteArrayOf(1, 2, 3), file.readBytes())
        assertEquals(File(ctx.filesDir, "imported").canonicalPath, file.parentFile!!.canonicalPath)
    }

    @Test fun ignoresNonImage() = runTest {
        assertTrue(copier.copy(listOf(shared("doc.pdf", byteArrayOf(4))), resolver).isEmpty())
    }

    // Tope por archivo (50 MB en la app; aquí 3 bytes): lo que pasa se salta y no deja la copia a medias.
    @Test fun overCap_skippedWithoutLeftover() = runTest {
        val dir = File(ctx.filesDir, "imported")
        val before = dir.list().orEmpty().toSet()
        val out = ImportCopier(ctx, maxBytes = 3).copy(listOf(shared("justa.png", byteArrayOf(1, 2, 3)), shared("grande.png", byteArrayOf(1, 2, 3, 4))), resolver)
        assertEquals(1, out.size)
        assertEquals(setOf(File(URI(out.single().value)).name), dir.list().orEmpty().toSet() - before)
    }

    private val hour = 3_600_000L
    private val now = 1_000 * hour

    private fun imported(name: String, ageMs: Long) =
        File(ctx.filesDir, "imported").apply { mkdirs() }.resolve(name).apply { writeBytes(byteArrayOf(1)); setLastModified(now - ageMs) }

    // Al arrancar se borra lo de más de 24 h que no usa nada; lo que se usa, o lo reciente (una vista previa abierta), no.
    @Test fun cleanUp_onlyOldAndUnused() = runTest {
        val oldUnused = imported("viejo.jpg", 25 * hour)
        val oldUsed = imported("usado.jpg", 25 * hour)
        val recent = imported("reciente.jpg", 23 * hour)
        copier.cleanUp(now) { setOf(MediaKey(Uri.fromFile(oldUsed).toString())) }
        assertFalse(oldUnused.exists())
        assertTrue(oldUsed.exists())
        assertTrue(recent.exists())
    }

    // Ante la duda se conserva: si no se puede saber qué se usa, no se borra nada. Sin nada viejo, ni se pregunta.
    @Test fun cleanUp_inUseUnknown_keepsAll() = runTest {
        val recent = imported("reciente.jpg", 23 * hour)
        copier.cleanUp(now) { error("no hace falta consultar la base de datos") }
        val old = imported("viejo.jpg", 25 * hour)
        assertTrue(runCatching { copier.cleanUp(now) { error("sin base de datos") } }.isFailure)
        assertTrue(old.exists())
        assertTrue(recent.exists())
    }
}
