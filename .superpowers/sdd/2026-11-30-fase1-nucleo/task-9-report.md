# Tarea 9 — Galería del teléfono: informe

Estado: DONE. Commit 7decec3.

## Implementado
- media/AlbumOrder.kt: RawBucket, orderAlbums (Cámara = relativePath "DCIM/Camera/", Favoritos si count>0, resto por latestTaken desc).
- media/MediaPermissions.kt: arrays por SDK (29-32 READ_EXTERNAL_STORAGE; 33 IMAGES+VIDEO; 34+ añade VISUAL_USER_SELECTED).
- media/MediaStoreRepository.kt: agrega por bucket en Kotlin (sin GROUP BY), solo imágenes, URIs content://media/external/images/media/<id>, items ordenados DATE_TAKEN (o DATE_ADDED*1000) desc, Favoritos con IS_FAVORITE=1 solo API 30+. access(): FULL/PARTIAL/NONE. albums() sin acceso devuelve vacío; items() NO traga SecurityException (documentado en KDoc).
- Manifiesto: 3 permisos READ_MEDIA_* + READ_EXTERNAL_STORAGE maxSdkVersion=32.
- AppGraph: `media` y `carousels` (CarouselRepository(db, media, SystemClockSource)).

## TDD
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.media.*"` con la implementación apartada: `e: AlbumOrderTest.kt:15:19 Unresolved reference 'orderAlbums'` (no compila).
- GREEN JVM: mismo comando, BUILD SUCCESSFUL (3 + 2 pruebas). `:app:testDebugUnitTest` completo: BUILD SUCCESSFUL, 63 pruebas.
- Instrumentada (emulador latidos, ANDROID_SERIAL=emulator-5554): MediaStoreRepositoryTest, tests=1 failures=0. Permisos concedidos con UiAutomation.grantRuntimePermission; imágenes borradas en finally. Emulador apagado con emu kill. No se tocó el POCO.

## Notas
- No hizo falta añadir dependencias androidTest (ext-junit ya incluye runner).
- Autoevaluación: nombre del álbum de cámara fijo "Cámara" tanto en Album.name como en AlbumRef.Bucket.name. Con acceso PARTIAL, MediaStore solo devuelve lo elegido; albums() lo refleja. UTF-8 verificado.
- Concierto: el test instrumentado depende de que el emulador no tenga otras imágenes en el bucket PaperCliffTest.

## Ronda de arreglos 1 (I1, I2)
- MediaStoreRepository: `items()` y `exists()` llaman a `requireAccess()` y lanzan `SecurityException("Sin permiso de fotos")` con acceso NONE; con PARTIAL devuelven lo visible. KDoc de la clase y de ambos métodos actualizado (nunca vacío/false por falta de permiso).
- Pruebas nuevas (Robolectric, permisos denegados con shadowOf(app).denyPermissions): MediaStoreRepositoryAccessTest.{access_withoutPermission_isNone, items_withoutPermission_throws, exists_withoutPermission_throws}.
- `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.media.*"` -> BUILD SUCCESSFUL; `./gradlew :app:testDebugUnitTest` -> BUILD SUCCESSFUL, 66 pruebas.
