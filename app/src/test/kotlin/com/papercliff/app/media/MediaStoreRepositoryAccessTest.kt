package com.papercliff.app.media

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class MediaStoreRepositoryAccessTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun denied(): MediaStoreRepository {
        shadowOf(app).denyPermissions(*MediaPermissions.required(android.os.Build.VERSION.SDK_INT))
        return MediaStoreRepository(app)
    }

    @Test fun access_withoutPermission_isNone() = runBlocking {
        assertEquals(MediaAccess.NONE, denied().access())
    }

    @Test fun items_withoutPermission_throws() {
        val repo = denied()
        assertThrows(SecurityException::class.java) { runBlocking { repo.items(AlbumRef.Favorites) } }
    }

    @Test fun exists_withoutPermission_throws() {
        val repo = denied()
        assertThrows(SecurityException::class.java) {
            runBlocking { repo.exists(MediaKey("content://media/external/images/media/1")) }
        }
    }
}
