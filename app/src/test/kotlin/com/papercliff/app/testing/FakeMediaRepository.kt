package com.papercliff.app.testing

import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.media.Album
import com.papercliff.app.media.MediaAccess
import com.papercliff.app.media.MediaRepository

class FakeMediaRepository(
    val albumItems: MutableMap<AlbumRef, List<MediaKey>> = mutableMapOf(),
    val missing: MutableSet<MediaKey> = mutableSetOf(),
    var accessLevel: MediaAccess = MediaAccess.FULL,
    /** Si no es nulo, `items()` lo lanza (p. ej. SecurityException por permiso revocado). */
    var itemsError: Throwable? = null,
    /** Se ejecuta en cada `items()`; las pruebas lo usan para comprobar desde dónde se llama. */
    var onItems: (() -> Unit)? = null,
) : MediaRepository {
    override suspend fun access() = accessLevel
    override suspend fun albums() = albumItems.map { (ref, items) ->
        Album(ref, (ref as? AlbumRef.Bucket)?.name ?: "Favoritos", items.size, items.firstOrNull())
    }
    override suspend fun items(ref: AlbumRef): List<MediaKey> {
        onItems?.invoke()
        itemsError?.let { throw it }
        return albumItems[ref].orEmpty()
    }
    override suspend fun exists(m: MediaKey) = m !in missing
}
