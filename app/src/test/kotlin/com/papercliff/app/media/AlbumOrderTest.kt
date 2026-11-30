package com.papercliff.app.media

import com.papercliff.app.domain.MediaKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumOrderTest {
    private val k1 = MediaKey("content://media/external/images/media/1")
    private val k2 = MediaKey("content://media/external/images/media/2")
    private val k3 = MediaKey("content://media/external/images/media/3")
    private val k4 = MediaKey("content://media/external/images/media/4")

    @Test fun camera_then_favorites_then_recent() {
        val out = orderAlbums(
            listOf(
                RawBucket(1, "Viajes", "Pictures/Viajes/", 18, 50, k1),
                RawBucket(2, "Camera", "DCIM/Camera/", 1204, 10, k2),
                RawBucket(3, "WhatsApp", "Pictures/WhatsApp/", 9, 90, k3),
            ),
            favoritesCount = 12, favoritesCover = k4,
        )
        assertEquals(listOf("Cámara", "Favoritos", "WhatsApp", "Viajes"), out.map { it.name })
        assertEquals(1204, out[0].count)
        assertEquals(12, out[1].count)
    }

    @Test fun noFavorites_hidden() { assertTrue(orderAlbums(listOf(), 0, null).isEmpty()) }
}
