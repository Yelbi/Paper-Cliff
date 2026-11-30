package com.papercliff.app.media

import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import com.papercliff.app.domain.AlbumRef
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MediaStoreRepositoryTest {
    @Test fun insertedImages_appearAsAlbumNewestFirst() = runBlocking {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val ua = inst.uiAutomation
        MediaPermissions.required(android.os.Build.VERSION.SDK_INT).forEach {
            ua.grantRuntimePermission(ctx.packageName, it)
        }
        val inserted = ArrayList<Uri>()
        try {
            for (t in 1L..3L) {
                val v = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "pc_test_$t.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PaperCliffTest/")
                    put(MediaStore.Images.Media.DATE_TAKEN, t)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)
                assertNotNull(uri)
                inserted += uri!!
            }
            val repo = MediaStoreRepository(ctx)
            assertEquals(MediaAccess.FULL, repo.access())
            val album = repo.albums().first { it.name == "PaperCliffTest" }
            assertEquals(3, album.count)
            val items = repo.items(album.ref as AlbumRef.Bucket)
            assertEquals(inserted.reversed().map { it.toString() }, items.map { it.value })
            assertEquals(true, repo.exists(items.first()))
        } finally {
            inserted.forEach { ctx.contentResolver.delete(it, null, null) }
        }
    }
}
