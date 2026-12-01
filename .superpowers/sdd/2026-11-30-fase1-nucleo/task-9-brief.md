### Task 9: Galería del teléfono

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/media/{MediaStoreRepository.kt, MediaPermissions.kt, AlbumOrder.kt}`
- Modify: `AppGraph.kt` (añade `media` y se lo pasa a `CarouselRepository`) y `AndroidManifest.xml`, con `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED` y `READ_EXTERNAL_STORAGE` con `maxSdkVersion="32"`.
- Test: `app/src/test/kotlin/com/papercliff/app/media/{MediaPermissionsTest.kt, AlbumOrderTest.kt}`, `app/src/androidTest/kotlin/com/papercliff/app/media/MediaStoreRepositoryTest.kt`

**Interfaces:**
- Consumes: `MediaRepository`, `Album` y `MediaAccess` (Tarea 8); `AlbumRef` y `MediaKey` (Tarea 4).
- Produces:
  - `class MediaStoreRepository(context: Context) : MediaRepository`
  - `object MediaPermissions { fun required(sdk: Int): Array<String> }`
  - `data class RawBucket(val id: Long, val name: String, val relativePath: String, val count: Int, val latestTaken: Long, val cover: MediaKey)`
  - `fun orderAlbums(buckets: List<RawBucket>, favoritesCount: Int, favoritesCover: MediaKey?): List<Album>`
- **Orden de los álbumes:**
  1. El bucket con `relativePath == "DCIM/Camera/"`, con el nombre «Cámara».
  2. «Favoritos», solo en API 30+ y si tiene más de 0 fotos (`IS_FAVORITE = 1`).
  3. El resto, por `latestTaken` descendente.
- En la Fase 1, `items` devuelve **solo imágenes**, ordenadas por `DATE_TAKEN` descendente (o `DATE_ADDED` si falta).

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
@RunWith(AndroidJUnit4::class)
class MediaPermissionsTest {
    @Test @Config(sdk = [29]) fun q() { assertArrayEquals(arrayOf(READ_EXTERNAL_STORAGE), MediaPermissions.required(29)) }
    @Test fun t() { assertArrayEquals(arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO), MediaPermissions.required(33)) }
    @Test fun u() { assertArrayEquals(arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED), MediaPermissions.required(34)) }
}
class AlbumOrderTest {
    @Test fun camera_then_favorites_then_recent() {
        val out = orderAlbums(listOf(RawBucket(1, "Viajes", "Pictures/Viajes/", 18, 50, k1), RawBucket(2, "Camera", "DCIM/Camera/", 1204, 10, k2), RawBucket(3, "WhatsApp", "Pictures/WhatsApp/", 9, 90, k3)), favoritesCount = 12, favoritesCover = k4)
        assertEquals(listOf("Cámara", "Favoritos", "WhatsApp", "Viajes"), out.map { it.name })
    }
    @Test fun noFavorites_hidden() { assertTrue(orderAlbums(listOf(), 0, null).isEmpty()) }
}
```

  La prueba instrumentada `MediaStoreRepositoryTest.insertedImages_appearAsAlbumNewestFirst` inserta 3 imágenes en `Pictures/PaperCliffTest/` con `DATE_TAKEN` de 1, 2 y 3. Comprueba que el álbum «PaperCliffTest» tiene `count == 3` y que `items` devuelve 3, 2 y 1. Al terminar, las borra.
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.media.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar.**
  - `MediaStoreRepository` cuenta por bucket en Kotlin, porque Android 10 no admite `GROUP BY`.
  - `access()`: en API 34+, FULL si `READ_MEDIA_IMAGES` está concedido; PARTIAL si solo lo está `READ_MEDIA_VISUAL_USER_SELECTED`; si no, NONE.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2 y `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.media.MediaStoreRepositoryTest`.
  - Expected: 5 pruebas JVM y 1 instrumentada superadas.
- [ ] **Paso 5: commit.** `git commit -m "Galería del teléfono: álbumes, Favoritos y permisos"`

