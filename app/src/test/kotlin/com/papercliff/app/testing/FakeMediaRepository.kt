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
) : MediaRepository {
    override suspend fun access() = accessLevel
    override suspend fun albums() = albumItems.map { (ref, items) ->
        Album(ref, (ref as? AlbumRef.Bucket)?.name ?: "Favoritos", items.size, items.firstOrNull())
    }
    override suspend fun items(ref: AlbumRef) = albumItems[ref].orEmpty()
    override suspend fun exists(m: MediaKey) = m !in missing
}
