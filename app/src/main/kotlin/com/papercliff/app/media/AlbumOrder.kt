package com.papercliff.app.media

import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey

/** Un bucket de MediaStore ya agregado en Kotlin (Android 10 no admite GROUP BY). */
data class RawBucket(
    val id: Long,
    val name: String,
    val relativePath: String,
    val count: Int,
    val latestTaken: Long,
    val cover: MediaKey,
)

const val CAMERA_RELATIVE_PATH = "DCIM/Camera/"
const val CAMERA_NAME = "Cámara"
const val FAVORITES_NAME = "Favoritos"

/**
 * Orden: «Cámara» (bucket DCIM/Camera/), «Favoritos» (solo si tiene fotos) y el resto
 * por `latestTaken` descendente.
 */
fun orderAlbums(buckets: List<RawBucket>, favoritesCount: Int, favoritesCover: MediaKey?): List<Album> {
    val camera = buckets.firstOrNull { it.relativePath == CAMERA_RELATIVE_PATH }
    val others = buckets.filter { it !== camera }.sortedByDescending { it.latestTaken }
    return buildList {
        camera?.let { add(Album(AlbumRef.Bucket(it.id, CAMERA_NAME), CAMERA_NAME, it.count, it.cover)) }
        if (favoritesCount > 0) add(Album(AlbumRef.Favorites, FAVORITES_NAME, favoritesCount, favoritesCover))
        others.forEach { add(Album(AlbumRef.Bucket(it.id, it.name), it.name, it.count, it.cover)) }
    }
}
