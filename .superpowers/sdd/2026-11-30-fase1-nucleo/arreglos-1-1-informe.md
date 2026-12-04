# Ronda de arreglos 1.1: informe

- Base: `ea8fee2`. Rama `fase1-nucleo`, 5 commits locales (uno por punto), sin push ni merge.
- Estado: **DONE_WITH_CONCERNS**. Los cinco puntos de `arreglos-1-1.md` están arreglados con sus pruebas. Las preocupaciones están al final.
- Pruebas: **JVM 245/245** (234 + 11 nuevas) e **instrumentadas 15/15** en `emulator-5554` (14 + 1 nueva). No toqué el umbral de las capturas (0,04).
- Teléfono: al POCO no le mandé nada. Todos los comandos llevan `adb -s emulator-5554` o `ANDROID_SERIAL=emulator-5554`, e `installDebug` respondió «Installed on 1 device».
- Comando JVM: `export JAVA_HOME=/home/yelbi/.local/opt/jdk-21.0.12.1+1; export PATH="$JAVA_HOME/bin:$PATH"; ./gradlew :app:testDebugUnitTest --tests …`. Los resultados los leí de los XML de `app/build/test-results/testDebugUnitTest/`.
- No toqué `progress.md` (ya venía modificado en el árbol y sigue sin commit), ni claves, ni `local.properties`. Los mensajes de commit y los archivos con tildes pasan `iconv`, y todos los commits terminan con la línea `Co-Authored-By`.

## Commits

| SHA | Asunto | Punto |
|---|---|---|
| `14f495b` | Motor: RenderLoop.release() ya no tumba el proceso al destruir el motor | 1 |
| `97d7357` | Motor: en el plan B, el bloqueo con su carrusel sin fotos publica NO_ITEMS y avisa | 2 |
| `edf9976` | Pantallas: un fallo inesperado ya no cierra la app (ni el fondo) | 3 |
| `a8b67b0` | Galería: la lista de cada álbum se guarda hasta que cambia MediaStore | 4 |
| `0da3002` | Importar: al arrancar se borran las copias viejas que no usa nada | 5 |

## Punto por punto

### 1. `RenderLoop.release()` (`14f495b`)
- **Cambio** (`engine/RenderLoop.kt`): `renderer.release()` y `egl.release()` van cada uno en su `try/catch (RuntimeException)` con `Log.w`, igual que `draw()` y `releaseWindow()`. Así, si falla el renderizador, el contexto EGL se suelta igual. `surfaceDestroyed()` ya estaba protegido.
- **Pruebas:** no añadí ninguna, porque solo probaría un doble de EGL (lo permite el punto). Compila. En el emulador, el motor de la vista previa del selector se destruyó al poner el fondo y no salió ningún `W/` ni `E/`.

### 2. Plan B: bloqueo con su carrusel sin fotos (`97d7357`)
- **Cambio:**
  - `ScreenProblems.staticLock(config, counted)`: solo actúa con `lockMode == STATIC`. Con carrusel en el bloqueo y 0 fotos en su plan, pone NO_ITEMS en LOCK y devuelve true solo al entrar, para avisar una sola vez. Sin carrusel en el bloqueo, lo quita. Con fotos no hace nada: eso lo decide `writeStaticLock` al cargar la foto. Nunca toca NO_PERMISSION.
  - `PaperCliffWallpaperService`: una función `staticLock()` lo evalúa **al apagar la pantalla** (en `send`, después de `refresh`) y **al recargar** (en `onReload`, después de `process(Tick)`). Al entrar, avisa con `Alerts.noItems` y el nombre del carrusel. Saqué el aviso de `loaded()` a `noItems(id)` para que lo usen las dos (nunca desde la vista previa).
  - `loadConfig` anota en `uncounted` los carruseles cuyo recuento lanzó `SecurityException`. Para esos, el 0 no cuenta como «sin fotos».
  - `EngineController`: con `c.lock?.itemCount == 0`, `staleLock = true`.
  - La foto fija que hubiera no se toca: con 0 fotos sigue sin emitirse `WriteStaticLock`.
- **Interpretaciones:**
  - *Decido por el plan, no cargando la foto.* El ruling dice «su plan tiene 0 fotos». Además, `frames.current(LOCK)` con el álbum vacío puede devolver la foto vieja de la rotación (si se movió a otro álbum, aún existe) y volvería a escribirla.
  - *Sin permiso no hay NO_ITEMS.* Sin permiso, `loadConfig` da 0 fotos. Con `loaded(LOCK, hasCarousel=true, …)` eso quitaría NO_PERMISSION, y la carga del inicio lo volvería a poner: un aviso en cada apagado. Por eso `staticLock` no toca NO_PERMISSION y salta los recuentos que lanzaron `SecurityException`.
    - Una lista propia vacía sí cuenta como «sin fotos», porque de verdad lo está.
  - *`staleLock = true` con 0 fotos (una línea en el controlador).* Sin ella, si el álbum se vaciaba después de escribir la foto fija y luego recuperaba una sola foto, nunca se volvía a escribir: con una foto no avanza. Entonces el NO_ITEMS no se quitaba nunca y el bloqueo seguía con la foto de antes.
- **Pruebas:**
  - `ScreenProblemsTest.staticLock_emptyPlan_noItemsOnce`: carrusel de bloqueo con 0 fotos en plan B → `true`, luego `false`; `{LOCK: NO_ITEMS}`; sin carrusel se quita.
  - `ScreenProblemsTest.staticLock_onlyCountedZero_leavesTheRest`: sin contar (sin permiso), con ANIMATED o con fotos no hace nada; con fotos no quita el NO_ITEMS que puso la escritura; con NO_PERMISSION, el estado sigue siendo NO_PERMISSION.
  - `EngineControllerTest.staticLock_emptyThenRefilled_writesAgain`: escribe, se vacía (sin escribir) y, al volver a tener una foto, escribe otra vez.
  - RED: primero no compila (`Unresolved reference 'staticLock'`). Con un stub que devolvía `false`, `--tests "…engine.EngineControllerTest" --tests "…engine.ScreenProblemsTest"` dio 38 pruebas y 2 fallos:
    - `staticLock_emptyThenRefilled_writesAgain`: `expected:<[WriteStaticLock, CancelTick]> but was:<[CancelTick]>`;
    - `staticLock_emptyPlan_noItemsOnce`: `AssertionError at ScreenProblemsTest.kt:56`.
  - GREEN: `--tests "com.papercliff.app.engine.*"` sin fallos; `EngineControllerTest` 33/0 y `ScreenProblemsTest` 5/0.

### 3. Protección común en los `launch` de los ViewModel (`edf9976`)
- **Cambio:**
  - Protección común `errorToasts(toasts, res)` en `ui/components/Toasts.kt`: un `CoroutineExceptionHandler` que anota el fallo (`Log.w`) y manda `R.string.toast_error`.
    - Texto nuevo en `strings.xml`: «Algo salió mal. Vuelve a intentarlo.».
    - Ahora va en **todos** los `viewModelScope.launch` de Inicio, Crear, Vista previa, Ajustes y Bienvenida (`launch(errors)` o `launch(Dispatchers.Default + errors)`), con `private val errors = errorToasts(_toasts, res)` en cada ViewModel.
    - En Vista previa, `errors` va antes de `loading`, por el orden de inicialización.
  - La cancelación nunca llega al manejador. Los `catch (SecurityException)` con «Paper Cliff no puede ver tus fotos» siguen igual.
  - Bienvenida no tenía avisos. `OnboardingViewModel` tiene ahora `toasts`, y la raíz los recoge (`PaperCliffRoot`, una línea).
  - **Crear:** el `catch (SecurityException)` de `finish()` pasa a `catch (e: Exception)`. Pone `saving = false` y llama a `publish()`; si no es `SecurityException`, la vuelve a lanzar (incluida la cancelación) y el aviso lo da `errors`.
- **Interpretación:** sin ese último cambio, tras el aviso genérico «Crear y aplicar» se quedaba desactivado (`nextEnabled = … && !saving`) y no se podía «volver a intentar». Vista previa ya reponía `applying` en un `finally`.
- **Pruebas:**
  - `HomeViewModelTest.pickCarousel_unexpectedError_toastsInsteadOfCrashing`: el repositorio lanza `IllegalStateException` → aviso genérico, y la asignación no cambia.
  - `OnboardingViewModelTest.finish_unexpectedError_toastsInsteadOfCrashing`: falla `markDone` → aviso genérico, y no navega.
  - `CreateViewModelTest.finish_unexpectedError_toastsAndAllowsRetry`: aviso genérico, y `nextEnabled` vuelve a ser true.
  - RED, con el texto y el canal ya puestos para que compilase: `--tests "…HomeViewModelTest" --tests "…OnboardingViewModelTest"` → 17 pruebas, 2 fallos, los dos con `UncompletedCoroutinesError: After waiting for 1m…` y `Suppressed: java.lang.IllegalStateException: fallo del repositorio` (y `…fallo al guardar`). Esa excepción sin atrapar es la que en la app cierra el proceso.
  - La de Crear, con `errors` ya puesto: `AssertionError` en `assertTrue(nextEnabled)`.
  - GREEN: `--tests "com.papercliff.app.ui.*"`, todo en verde: `HomeViewModelTest` 12/0, `OnboardingViewModelTest` 5/0, `CreateViewModelTest` 12/0, `PreviewViewModelTest` 8/0, `SettingsViewModelTest` 10/0, y las capturas sin cambios.

### 4. Caché de la lista de cada álbum (`a8b67b0`)
- **Cambio** (`media/MediaStoreRepository.kt`):
  - `lists: ConcurrentHashMap<Pair<MediaAccess, AlbumRef>, List<MediaKey>>`.
  - Un `ContentObserver(null)` registrado en el `init` sobre `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`, con descendientes. En `onChange` vacía la caché y sube un contador (`AtomicInteger`).
  - `items()`:
    1. Comprueba el permiso primero (`requireAccess()` devuelve ahora el acceso).
    2. Mira la caché.
    3. Si no está, consulta, y solo guarda el resultado si el contador no cambió durante la consulta. Así, un cambio que llega a media consulta no deja guardada la lista vieja.
  - `albums()` y `exists()` no cambian.
- **Interpretaciones:**
  - *El acceso va en la clave.* Al pasar de PARTIAL a FULL el proceso no muere, y la caché seguiría enseñando solo las fotos visibles antes.
  - *Lo que ya funcionaba se mantiene.* Sin permiso, `SecurityException` aunque la lista esté guardada. Una foto borrada avisa a MediaStore y vacía la caché, y el camino `FileNotFoundException` → `dropMissing` no cambia.
  - Sin caducidad por tiempo, como dice el ruling.
- **Pruebas:**
  - JVM `MediaStoreRepositoryCacheTest` (Robolectric, con un `ContentProvider` de `media` que cuenta las consultas):
    - `items_queriedOnce_untilGalleryChanges`: dos lecturas del mismo álbum hacen 1 consulta; tras `notifyChange` sobre `…/images/media/8`, 2;
    - `items_withoutPermission_throwsEvenIfCached`.
  - RED: `--tests "com.papercliff.app.media.*"` → `items_queriedOnce_untilGalleryChanges FAILED — expected:<1> but was:<2>`.
  - GREEN: `media.*` sin fallos (`MediaStoreRepositoryCacheTest` 2/0, `MediaStoreRepositoryAccessTest` 3/0).
  - Instrumentada nueva `MediaStoreRepositoryTest.newImage_refreshesCachedAlbum`, con el MediaStore de verdad en el emulador. Inserta una foto, guarda la lista (1), inserta otra y espera hasta 5 s a que el observador la vacíe: lee las 2, de la más nueva a la más vieja.
    - Si el observador no saltara, la lista guardada seguiría en 1 y la prueba fallaría.
    - `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.media.MediaStoreRepositoryTest` → «Starting 2 tests … Finished 2 tests», `BUILD SUCCESSFUL`.

### 5. Limpieza de `filesDir/imported/` (`0da3002`)
- **Cambio:**
  - `ImportCopier.cleanUp(now, inUse)`:
    - toma los archivos de `imported/` con más de 24 h (`lastModified`);
    - si no hay ninguno, vuelve **sin consultar** la base de datos;
    - si los hay, pide `inUse()` y borra los que no estén en uso;
    - si `inUse()` falla, el fallo sale y no se borra nada.
  - `CarouselRepository.mediaInUse()`: las listas de los carruseles, las fotos fijas (`ScreenAssignment.Fixed`) y las rotaciones (bolsa y `temp`).
  - `PaperCliffApp.onCreate`: `CoroutineScope(Dispatchers.IO).launch { try { cleanUp(…) } catch (e: Exception) { Log.w(…) } }`.
- **Interpretaciones:**
  - *Ante la duda, se conserva:*
    - Comparo por nombre de archivo (un uuid), no por la ruta entera: si una clave guardada tuviera otra forma de la ruta (`/data/data` o `/data/user/0`), con la ruta completa se borraría un archivo en uso.
    - Un error al leer los datos no borra nada.
  - Las ediciones (`media_edit`) no cuentan como uso, porque el ruling solo nombra listas, fotos fijas y rotación. Una edición huérfana no hace daño.
  - Que no consulte nada si no hay archivos viejos también evita abrir la base de datos en cada arranque, y en cada prueba Robolectric, donde `PaperCliffApp` también arranca.
- **Pruebas:**
  - `ImportCopierTest.cleanUp_onlyOldAndUnused`: uno viejo sin usar se borra; uno viejo en uso y uno reciente sin usar se conservan.
  - `ImportCopierTest.cleanUp_inUseUnknown_keepsAll`: sin nada viejo, `inUse` ni se llama; si `inUse` falla, no se borra nada.
  - `CarouselRepositoryTest.mediaInUse_listsFixedAndRotation`: lista `a1, a2`, temporal `t` (solo en la rotación) y foto fija `f`.
  - RED con stubs: `--tests "…ImportCopierTest" --tests "…CarouselRepositoryTest"` → 22 pruebas, 3 fallos (`AssertionError` ×2 y `expected:<[a1, a2, t, f]> but was:<[]>`).
  - GREEN: `ImportCopierTest` 5/0 y `CarouselRepositoryTest` 17/0.

## Suites completas
- **JVM:** `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL`, **245 pruebas, 0 fallos, 0 errores, 0 omitidas**, sumadas de los XML. Son 234 + 11 nuevas:
  - punto 2: 3;
  - punto 3: 3;
  - punto 4: 2;
  - punto 5: 3.
- **Instrumentadas:** `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest` → «Starting 15 tests on papercliff_a16(AVD) - 16 … Finished 15 tests», `BUILD SUCCESSFUL`. `BitmapLoaderTest` 2/0, `MediaStoreRepositoryTest` 2/0 (una nueva) y `WallpaperRendererTest` 11/0.
- Capturas: el umbral sigue en 0,04 y las pruebas de capturas JVM pasan sin cambios.

## Comprobación en el emulador (`emulator-5554`)
1. Preparación:
   - `ANDROID_SERIAL=emulator-5554 ./gradlew :app:installDebug` → «Installed on 1 device».
   - `pm grant` de `READ_MEDIA_IMAGES` y `POST_NOTIFICATIONS`.
   - `DebugSeedReceiver` con `n 3`, `interval 1` y `wait false`.
   - `CHANGE_LIVE_WALLPAPER`, «Set wallpaper» y «Home screen and lock screen» (`mWhich=3`, `mWallpaperComponent=…PaperCliffWallpaperService`).
2. El fondo cambia solo cada minuto: `cambio carrusel=1 item=…/22 animado=true` y luego `…/27` y `…/23`.
3. Apagar y encender (`KEYCODE_SLEEP` y `KEYCODE_WAKEUP`, pasando por el bloqueo) sin avisos.
4. Limpieza:
   - Con `run-as` creé `files/imported/viejo.jpg` (fecha 30/11) y `reciente.jpg` (ahora).
   - Al reiniciar el proceso (`kill -9` desde `run-as`; PID 5051 → 5096), `viejo.jpg` desaparece y `reciente.jpg` se queda.
   - El fondo sigue siendo Paper Cliff y vuelve a cambiar en el proceso nuevo.
5. `logcat`: ningún `W/` ni `E/` de `PaperCliff`, ningún `AndroidRuntime` y el búfer `crash` vacío.
- Por error de comillas, el primer intento de crear los archivos falló, así que el proceso se reinició dos veces (4788 → 5051 → 5096). El sistema no quitó el fondo.
- No probé en el emulador el punto 2 (vaciar un álbum en plan B con el bloqueo STATIC) ni el 3 (forzar un fallo de la base de datos). Los cubren las pruebas JVM.

## Preocupaciones
1. **Punto 2, el aviso tarda en irse.** Tras arreglarlo, el NO_ITEMS del bloqueo no se quita al momento:
   - Si el álbum vuelve a tener fotos, se quita en el siguiente apagado en el que se escriba la foto fija.
   - Si el usuario le pone otro carrusel con fotos (al recargar), también se quita en el siguiente apagado.
   - Lo dejé así a propósito. Si `staticLock` lo quitara al ver fotos en el plan, al apagar borraría el NO_ITEMS que acaba de poner `writeStaticLock` cuando ninguna foto se puede abrir. El aviso saldría entonces sin barra en Inicio, y otra vez en cada escritura.
   - Si se quiere que desaparezca al recargar, habría que distinguir quién lo puso.
2. **Punto 2, recuento viejo.** El recuento del plan del bloqueo es el de la última `loadConfig`. Si el álbum se vacía desde la galería sin que nada recargue la configuración (ni un cambio del inicio ni una edición en la app), el NO_ITEMS llega con el primer `loadConfig` posterior. Esto ya pasaba antes con el número de fotos del controlador.
3. **Punto 2, cambio en el controlador.** Hay una línea nueva en `EngineController` (`staleLock = true` con 0 fotos) que el ruling no nombra. Sin ella, el NO_ITEMS no se iría nunca en el caso de una sola foto (explicado arriba).
   - Las 33 pruebas del controlador siguen en verde.
   - No actualicé el texto de la resolución 15 en el plan ni en `task-11-resoluciones.md`.
4. **Punto 3, flujos sin cubrir.** La protección cubre los `launch`, como pide el ruling. Los flujos de estado (`stateIn(viewModelScope)`, que combinan la base de datos) no pasan por ella: un fallo al leerlos seguiría cerrando la app.
5. **Punto 4, nivel de acceso PARTIAL.** Con acceso PARTIAL (Android 14+), si el usuario cambia la selección de fotos visibles sin cambiar el nivel de acceso, la caché solo se vacía si MediaStore avisa a los observadores. No lo comprobé.
6. **Punto 5.** Una vista previa abierta más de 24 h con una foto compartida que no se aplicó podría perder el archivo en el siguiente arranque. Es el límite que da el ruling.
