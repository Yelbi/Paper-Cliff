package com.papercliff.app.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Galería real vía MediaStore (solo imágenes en la Fase 1).
 *
 * `albums()` devuelve una lista vacía si no hay acceso. `items()` y `exists()` nunca
 * informan de un álbum vacío ni de una foto inexistente por falta de permiso: con acceso
 * NONE lanzan `SecurityException` (MediaStore no la lanza por sí solo en Android 10+,
 * devuelve un cursor vacío). Con acceso PARTIAL devuelven lo que es visible.
 *
 * La lista de cada álbum se guarda hasta que cambia la galería: un `ContentObserver` sobre sus imágenes la vacía con
 * cualquier alta, baja o cambio. No caduca con el tiempo: al retirar un permiso, Android termina el proceso.
 */
class MediaStoreRepository(context: Context) : MediaRepository {
    private val appContext = context.applicationContext
    private val resolver get() = appContext.contentResolver
    private val images: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    /** Por acceso y álbum: al pasar de PARTIAL a FULL (sin reiniciar el proceso) se ven más fotos. */
    private val lists = ConcurrentHashMap<Pair<MediaAccess, AlbumRef>, List<MediaKey>>()
    private val changes = AtomicInteger() // una consulta que coincide con un cambio no se guarda: podría ser la de antes

    init {
        resolver.registerContentObserver(images, true, object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                changes.incrementAndGet()
                lists.clear()
            }
        })
    }

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(appContext, p) == PackageManager.PERMISSION_GRANTED

    override suspend fun access(): MediaAccess = when {
        Build.VERSION.SDK_INT >= 34 -> when {
            granted(Manifest.permission.READ_MEDIA_IMAGES) -> MediaAccess.FULL
            granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.PARTIAL
            else -> MediaAccess.NONE
        }
        Build.VERSION.SDK_INT >= 33 ->
            if (granted(Manifest.permission.READ_MEDIA_IMAGES)) MediaAccess.FULL else MediaAccess.NONE
        else ->
            if (granted(Manifest.permission.READ_EXTERNAL_STORAGE)) MediaAccess.FULL else MediaAccess.NONE
    }

    private class Row(val id: Long, val bucketId: Long, val bucket: String, val path: String, val taken: Long)

    private fun key(id: Long) = MediaKey(ContentUris.withAppendedId(images, id).toString())

    private fun query(selection: String?): List<Row> {
        val proj = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
        )
        val out = ArrayList<Row>()
        resolver.query(images, proj, selection, null, null)?.use { c ->
            while (c.moveToNext()) {
                val taken = if (c.isNull(4) || c.getLong(4) <= 0) c.getLong(5) * 1000 else c.getLong(4)
                out += Row(c.getLong(0), c.getLong(1), c.getString(2) ?: "", c.getString(3) ?: "", taken)
            }
        }
        return out
    }

    private fun favoritesSelection(): String? =
        if (Build.VERSION.SDK_INT >= 30) "${MediaStore.MediaColumns.IS_FAVORITE} = 1" else null

    override suspend fun albums(): List<Album> = withContext(Dispatchers.IO) {
        if (access() == MediaAccess.NONE) return@withContext emptyList()
        val rows = query(null)
        val buckets = rows.groupBy { it.bucketId }.map { (id, list) ->
            val newest = list.maxWith(compareBy<Row> { it.taken }.thenBy { it.id })
            RawBucket(id, newest.bucket, newest.path, list.size, newest.taken, key(newest.id))
        }
        val favs = favoritesSelection()?.let { sel ->
            query(sel).sortedWith(compareByDescending<Row> { it.taken }.thenByDescending { it.id })
        }.orEmpty()
        orderAlbums(buckets, favs.size, favs.firstOrNull()?.let { key(it.id) })
    }

    private suspend fun requireAccess(): MediaAccess =
        access().also { if (it == MediaAccess.NONE) throw SecurityException("Sin permiso de fotos") }

    /** @throws SecurityException si no hay permiso de fotos (nunca devuelve vacío por eso, ni aunque esté guardada). */
    override suspend fun items(ref: AlbumRef): List<MediaKey> = withContext(Dispatchers.IO) {
        val cacheKey = requireAccess() to ref
        lists[cacheKey]?.let { return@withContext it }
        val seen = changes.get()
        val rows = when (ref) {
            is AlbumRef.Bucket -> query("${MediaStore.Images.Media.BUCKET_ID} = ${ref.id}")
            AlbumRef.Favorites -> favoritesSelection()?.let { query(it) }.orEmpty()
        }
        rows.sortedWith(compareByDescending<Row> { it.taken }.thenByDescending { it.id }).map { key(it.id) }
            .also { if (changes.get() == seen) lists[cacheKey] = it }
    }

    /** @throws SecurityException si no hay permiso de fotos (nunca devuelve false por eso). */
    override suspend fun exists(m: MediaKey): Boolean = withContext(Dispatchers.IO) {
        requireAccess()
        try {
            resolver.query(Uri.parse(m.value), arrayOf(MediaStore.Images.Media._ID), null, null, null)
                ?.use { it.count > 0 } ?: false
        } catch (e: SecurityException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
