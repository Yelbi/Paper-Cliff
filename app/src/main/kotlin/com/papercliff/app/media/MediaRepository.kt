package com.papercliff.app.media

import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey

data class Album(val ref: AlbumRef, val name: String, val count: Int, val cover: MediaKey?)

enum class MediaAccess { FULL, PARTIAL, NONE }

interface MediaRepository {
    suspend fun access(): MediaAccess
    suspend fun albums(): List<Album>
    suspend fun items(ref: AlbumRef): List<MediaKey>
    suspend fun exists(m: MediaKey): Boolean
}
