package com.papercliff.app.media

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowContentResolver

/** La lista de cada álbum se lee de MediaStore una vez y se vuelve a leer solo cuando cambia la galería. */
@RunWith(AndroidJUnit4::class)
class MediaStoreRepositoryCacheTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var queries = 0

    /** Una galería con una foto en el álbum 1 que cuenta las consultas. */
    private val gallery = object : ContentProvider() {
        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
            queries++
            return MatrixCursor(projection).apply { addRow(arrayOf<Any>(7L, 1L, "Cámara", "DCIM/Camera/", 1_000L, 1L)) }
        }
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
    }

    @Test fun items_queriedOnce_untilGalleryChanges() = runBlocking {
        shadowOf(app).grantPermissions(*MediaPermissions.required(Build.VERSION.SDK_INT))
        ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY, gallery)
        val repo = MediaStoreRepository(app)
        val camera = AlbumRef.Bucket(1, "Cámara")
        val photo = listOf(MediaKey("content://media/external/images/media/7"))

        assertEquals(photo, repo.items(camera))
        assertEquals(photo, repo.items(camera))
        assertEquals(1, queries)

        app.contentResolver.notifyChange(Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "8"), null)
        assertEquals(photo, repo.items(camera))
        assertEquals(2, queries)
    }

    // Sin permiso sigue lanzando SecurityException aunque la lista esté guardada: nunca «vacío» por falta de permiso.
    @Test fun items_withoutPermission_throwsEvenIfCached() = runBlocking {
        val perms = MediaPermissions.required(Build.VERSION.SDK_INT)
        shadowOf(app).grantPermissions(*perms)
        ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY, gallery)
        val repo = MediaStoreRepository(app)
        repo.items(AlbumRef.Bucket(1, "Cámara"))
        shadowOf(app).denyPermissions(*perms)
        val thrown = runCatching { repo.items(AlbumRef.Bucket(1, "Cámara")) }.exceptionOrNull()
        assertEquals(SecurityException::class.java, thrown?.javaClass)
    }
}
