# Revisión final de la Fase 1: informe de la ronda de arreglos

- Base: `69a665b` (código = `f4928b0`). Rama `fase1-nucleo`, 13 commits locales, sin push ni merge.
- Estado: **DONE_WITH_CONCERNS**. Los 11 puntos de `revision-final-hallazgos.md` están arreglados. En el emulador salieron dos fallos que venían de mis propios cambios y también están arreglados (punto 3 y punto 6, abajo). Las preocupaciones van al final.
- Pruebas: **JVM 234/234** (222 + 12 nuevas) e **instrumentadas 14/14** en `emulator-5554`. El umbral de las capturas (0,04) no se tocó.
- Teléfono: no le mandé nada al POCO. Todos los comandos llevan `adb -s emulator-5554` o `ANDROID_SERIAL=emulator-5554`, y `installDebug` respondió «Installed on 1 device».
- Registros, en esta carpeta (git los ignora): `rf-all-jvm.log`, `rf-all-instr.log`, `rf-install*.log` y las capturas en `rf-fotos/`.

## Commits

| SHA | Asunto | Punto |
|---|---|---|
| `7d7ec1d` | Rotación: reconcile lineal con orden Aleatorio | 2 |
| `562663b` | Motor: Tick en cada vencimiento futuro y widget sin negativos | 3 |
| `4082a99` | Crear: sin carrusel en el inicio, el nuevo va a «Bloqueo e inicio» | 4 (a) |
| `690976c` | Motor: un problema por pantalla y sin NO_ITEMS en una pantalla sin carrusel | 4 (b) y 5 |
| `c10c3bd` | Avisos: sin permiso de fotos | 6 |
| `33e8255` | Motor: un fallo de EGL ya no tumba el proceso | 1 |
| `3037902` | MainActivity: EXTRA_IMPORTED solo acepta las copias de ImportCopier | 7 |
| `0cc6aca` | Importar: tope de 50 MB por archivo | 8 |
| `90ef9f6` | Raíz: el ViewModel de la bienvenida ya no retiene la actividad | 9 |
| `0197454` | Inicio: las tarjetas de fotos atenúan como el fondo | 10 |
| `c9493d8` | Verificación: dos carruseles, adb -s, ruta absoluta y tres puntos nuevos | 11 |
| `e1ed9c4` | Inicio: «Al apagar la pantalla» parte en dos líneas sin pisar la etiqueta | 3 (visto en el emulador) |
| `de0def9` | Motor: sin permiso de fotos, el problema va a las dos pantallas | 5 y 6 (visto en el emulador) |

Todos los mensajes van en UTF-8 y terminan con la línea `Co-Authored-By`. Los archivos tocados pasan `iconv`. No hay claves, `local.properties` ni `progress.md` en ningún commit.

Comando de pruebas: `export JAVA_HOME=/home/yelbi/.local/opt/jdk-21.0.12.1+1; export PATH="$JAVA_HOME/bin:$PATH"; ./gradlew :app:testDebugUnitTest --tests …`. Los resultados los leí de los XML de `app/build/test-results/testDebugUnitTest/`.

## Punto por punto

### 1. Un fallo de EGL tumba el proceso (`33e8255`)
- **Cambio** (`engine/RenderLoop.kt`):
  - `draw()` envuelve `makeCurrent`/`draw`/`swap`/Choreographer en `try/catch (RuntimeException)` con log. Así queda cubierto también el FrameCallback.
  - `surfaceDestroyed()` y el release de `surfaceChanged()` pasan por `releaseWindow()`, que atrapa y anota, y deja `window = null` en cualquier caso. `release()` (lo usa `onDestroy`) pasa por ahí.
  - Además, crear la `WindowSurface` en `surfaceChanged` atrapa `RuntimeException` en vez de solo `IllegalStateException`. EGL14 lanza `IllegalArgumentException` con una ventana no válida, y era otra salida del mismo tipo.
- **Pruebas:** no añadí ninguna, porque solo probaría un doble de EGL. Lo cubren el razonamiento y el emulador: giro a horizontal y vuelta (`user_rotation 1` → `0`), apagar y encender, y quitar el bloqueo. El PID se mantuvo (13027) y el búfer `crash` quedó vacío.

### 2. `Rotation.reconcile` O(n²) (`7d7ec1d`)
- **Cambio** (`domain/Rotation.kt`): `val kept = survivors.toSet()` una sola vez, y `items.filter { it !in kept }`.
- **Prueba** `RotationTest.reconcile_random_bigAlbum_keepsBagOrderThenNew` (`@Test(timeout = 2_000)`): 20 000 fotos en Aleatorio; se quita una y se añaden dos. Comprueba que el resultado es el mismo de antes: supervivientes en el orden de la bolsa y luego las nuevas.
  - RED: `--tests "com.papercliff.app.domain.RotationTest"` → `reconcile_random_bigAlbum_keepsBagOrderThenNew FAILED — org.junit.runners.model.TestTimedOutException at RotationTest.kt:28` (11 pruebas, 1 falla).
  - GREEN: con `CarouselRepositoryTest`, `RotationTest` 11/0 y `CarouselRepositoryTest` 16/0. La prueba tarda 0,064 s.

### 3. Widget en negativo e Inicio sin «Al apagar la pantalla» (`562663b` y `e1ed9c4`)
- **(a) R11** (`engine/EngineController.kt`): con la pantalla encendida, `ScheduleTick` en el mínimo de `last + intervalo` de los planes con avance automático (más de una foto y sin pausa) que sea **> now**, se vean o no y esperen o no. Con la pantalla apagada o sin ninguno, `CancelTick`. Un vencimiento ya pasado nunca se programa, así que no hay bucle. R11 del plan está reescrita y la lista de pruebas, al día (`docs/superpowers/plans/2026-11-30-fase1-nucleo.md`).
- **(b)** `WidgetUpdater.countdown`: `running` exige además `remaining > 0`.
- **(c)** `PaperCliffWallpaperService.send`: el widget se refresca en `Tick`, `ScreenOn` y `UserPresent`, después de `publish()` (el mecanismo `widgetDirty` de siempre).
- **(d)** `WidgetUpdater.refresh` va dentro de un `Mutex` (`refreshing.withLock`). Así quedan serializados todos sus llamadores: `updateAll`, `NextChangeWidget.onUpdate` y `WallpaperCheckWorker`.
- **Inicio:** no hizo falta tocar `HomeUiState`. La etiqueta sale cuando la pestaña está en `pending`, y ahora el Tick lo publica a su hora.
  - En el emulador la etiqueta a 28 sp no cabe en una línea al lado de los dos botones (412 dp). Con `fixedLine` la segunda línea pisaba «PRÓXIMO CAMBIO»: capturas `4a`/`4b-antes-al-apagar-pisa-etiqueta.png`.
  - Era un fallo latente de la T15 que ahora se vería a diario. Lo arreglé en `e1ed9c4` (`CountdownBlock.kt`: sin `fixedLine` solo en ese caso, a 28 sp). Queda en dos líneas, sin pisar nada: `5-despues-al-apagar-dos-lineas.png`. La cuenta atrás normal no cambia.
- **Pruebas:**
  - `EngineControllerTest`: `tick_onlyForVisibleNoWait_atNextDue` se sustituye por `tick_screenOn_atNextFutureDue` (ScreenOn sin verse ya programa a los 10 min), y se añade `tick_wait_atEachFutureDue_neverPast`, el caso con «Esperar»: bloqueo de 5 min e inicio de 10 min, los dos esperando y con el bloqueo a la vista. El Tick va a los 5 min; a los 5 queda pendiente {1} y se programa a los 10; a los 10 queda pendiente {1, 2} y sale `CancelTick`.
  - `WidgetUpdaterTest`: el ayudante `cd()` usa ahora un carrusel real de 10 min. Así `countdown_runsNormally` comprueba `Countdown(540000, true)`; antes pasaba con 0 restantes y `running = true`, que era justo el fallo. Se añade `countdown_zeroLeft_stopsAtZero`.
  - RED: `--tests "…engine.EngineControllerTest" --tests "…widget.WidgetUpdaterTest"` → 43 pruebas, 3 fallos:
    - `tick_wait_atEachFutureDue_neverPast`: `expected:<[ScheduleTick(atMillis=300000)]> but was:<[CancelTick]>`;
    - `tick_screenOn_atNextFutureDue`: `expected:<[ScheduleTick(atMillis=600000)]> but was:<[CancelTick]>`;
    - `countdown_zeroLeft_stopsAtZero`: `expected:<Countdown(remainingMs=0, running=false)> but was:<Countdown(remainingMs=0, running=true)>`.
  - GREEN: `engine.*`, `WidgetUpdaterTest` y `ui.home.*`, 76 pruebas y 0 fallos.
  - Las demás pruebas del controlador que miran el temporizador no cambian: R10, R12, R13, R14 y la Resolución 15.

### 4. Destino por defecto del primer carrusel y NO_ITEMS falso (`4082a99` y `690976c`)
- **(a)** `CreateViewModel.loadScreens`: `if (editId == null && home == null) target = Target.BOTH`. Con carrusel en el inicio sigue DISTINCT. Al editar no cambia nada. En la línea «Carrusel nuevo por defecto» de las Global Constraints del plan añadí la excepción.
  - Pruebas: `defaults_matchSpec` ahora asigna un carrusel al inicio y espera DISTINCT; se añade `defaultTarget_withoutHomeCarousel_isBoth`.
  - RED: `--tests "…ui.create.CreateViewModelTest"` → `defaultTarget_withoutHomeCarousel_isBoth FAILED — UncompletedCoroutinesError: After waiting for 1m, the test body did not run to completion`. El destino nunca dejaba de ser DISTINCT.
  - GREEN: `ui.create.*` da `CreateViewModelTest` 11/0 (la nueva tarda 0,035 s) y `CreateScreenshotTest` 6/0.
- **(b)** Una pantalla sin carrusel (`None`, y también una foto fija) no publica NO_ITEMS. Lo decide `ScreenProblems.loaded(screen, hasCarousel, hasPhoto)` y lo usan `refresh()` y `writeStaticLock()`.
  - Prueba `ScreenProblemsTest.noCarousel_noItemsNotPublished`. RED: no compila (`Unresolved reference 'ScreenProblems'`). GREEN abajo, en el punto 5.

### 5. Un problema por pantalla (`690976c` y `de0def9`)
- **Cambio:**
  - `EngineStatus.problem` pasa a `problems: Map<Screen, EngineProblem>`, con la clase pura `engine/ScreenProblems.kt`.
  - `writeStaticLock()` anota el problema del bloqueo con `loaded(LOCK, …)` y avisa al entrar en NO_ITEMS, con el nombre del carrusel.
  - `HomeUiState` lee `problems[target]`, y el resto del motor (`refresh`, el aviso de NO_ITEMS y `publish`) usa lo mismo.
- **Interpretación (comprobada en el emulador):**
  - NO_ITEMS es de cada pantalla. NO_PERMISSION es de toda la app y se publica en las dos.
  - En la primera versión (`690976c`) NO_PERMISSION solo iba a la pantalla que se cargaba. En el emulador, tras `pm revoke`, la pestaña Bloqueo, la que abre Inicio, no enseñaba la barra (`8a-antes-sin-permiso-pestana-bloqueo-sin-barra.png`). En HyperOS el bloqueo con un álbum ni se carga (sin permiso tiene 0 fotos y no sale `WriteStaticLock`).
  - Lo corregí en `de0def9`. Lo quita una carga sin `SecurityException` de una pantalla con carrusel o con foto. Una pantalla vacía no lo quita, porque no prueba que haya permiso.
- **Pruebas:**
  - `ScreenProblemsTest`: `noItems_perScreen_entersOnce` y `noPermission_bothScreens_entersOnce`.
  - `HomeViewModelTest`: `noItems_showsReason` y `noPermission_showsBanner` pasan a usar el mapa, y se añade `noItems_onlyOnItsTab` (NO_ITEMS del inicio: barra con «Calma» en Inicio y ninguna en Bloqueo).
  - RED: no compila (`No parameter with name 'problems' found`; en `de0def9`, `No value passed for parameter 'screens'`).
  - GREEN, en las dos versiones: `engine.*`, `ui.home.*` y `notify.*` en verde, con `ScreenProblemsTest` 3/0 y `HomeViewModelTest` 11/0.

### 6. Aviso sin permiso de fotos (`c10c3bd` y `de0def9`)
- **Cambio:**
  - `Alerts.noPermission(c)` con id fijo 4, título `R.string.banner_no_permission` («Paper Cliff no puede ver tus fotos»), texto nuevo `alert_no_permission_text` («Toca para revisar el permiso de fotos.») y `appIntent`. Usa el mismo `post()` de siempre: canal «avisos», `areNotificationsEnabled()` y `catch` total.
  - El motor avisa solo al entrar (`ScreenProblems.noPermission()` devuelve true) y nunca desde la vista previa.
- **Pruebas:**
  - `AlertsTest.noPermission_titleText_opensApp`: título, texto y que el `PendingIntent` abre `MainActivity`. RED: `Unresolved reference 'noPermission'`. GREEN: `AlertsTest` 5/0.
  - Lo de entrar una sola vez lo comprueba `ScreenProblemsTest.noPermission_bothScreens_entersOnce`.
- **Emulador:** con `pm revoke` el proceso se reinicia y sale un solo aviso (`id=4`, `channel=avisos`, importancia 2) con ese título y ese texto. Inicio enseña la barra con «Abrir ajustes» en las dos pestañas (`11-despues-sin-permiso-pestana-bloqueo-con-barra.png`). Con `pm grant` y una vuelta al escritorio desaparece de las dos.

### 7. `MainActivity` y `EXTRA_IMPORTED` (`3037902`)
- **Cambio:**
  - `ImportCopier.isCopy(key)`: solo `file://` cuyo padre canónico sea `filesDir/imported`; nunca lanza (`runCatching`).
  - `importedKeys(i, copier)` filtra con ella; si no queda ninguna, null.
- **Prueba** `MainActivityTest.importedKeys_onlyOwnCopies`: rechaza `content://media/…`, `file:///sdcard/…`, `imported/../../databases/…`, `demo:` y `file://`, y de una mezcla se queda solo con la copia propia. `importedKeys_notAgainFromRecents` usa ahora claves de copia.
  - RED de comportamiento (la prueba nueva contra la firma vieja, de forma temporal): `expected null, but was:<[MediaKey(value=content://media/external/images/media/7), MediaKey(value=file:///sdcard/Pictures/a.jpg), …`. Con la firma nueva, no compila.
  - GREEN: `MainActivityTest` 2/0 e `ImportCopierTest` 2/0.
- **Emulador:**
  - `am start … --esal com.papercliff.app.IMPORTED "content://…/22,file:///sdcard/…,…/imported/../databases/x"` llega por `onNewIntent` y la app se queda en Inicio.
  - Control positivo: compartir de verdad (`SEND` con `content://media/external/images/media/22` a `ImportActivity`) deja la copia en `files/imported/<uuid>.jpg` y abre la vista previa (`12-importar-propia-abre-vista-previa.png`). La comparación canónica funciona con `/data/user/0`.

### 8. Tope de `ImportCopier` (`0cc6aca`)
- **Cambio:**
  - `ImportCopier(context, maxBytes = 50L * 1024 * 1024)`. La copia es un bucle con `check(total <= maxBytes)`; al pasarse, el `catch` existente borra la copia a medias y se salta el archivo.
  - Exactamente 50 MiB entra.
  - La limpieza de `imported/` sigue diferida.
- **Prueba** `ImportCopierTest.overCap_skippedWithoutLeftover`: con un tope de 3 bytes, 3 bytes entran y 4 se saltan, y en la carpeta solo queda un archivo nuevo.
  - RED: no compila (`No parameter with name 'maxBytes'`). Además hice un RED de comportamiento con la copiadora vieja y un archivo de 50 MiB + 1: `expected:<1> but was:<2>`.
  - GREEN: `ImportCopierTest` 3/0.
  - También lo comprobé con el tope real (50 MiB justos entran y 50 MiB + 1 se saltan sin dejar resto) usando una versión temporal de la prueba, que no está en el commit.

### 9. Fuga de la actividad (`90ef9f6`)
- **Cambio:** en `PaperCliffRoot.kt`, el inicializador toma `val app = context.applicationContext`, y la lambda que guarda `OnboardingViewModel` solo usa `app` (como `HomeScreen` y `SettingsScreen`).
- **Pruebas:** solo razonamiento. `PaperCliffRootTest` y `Onboarding*` siguen en verde.

### 10. Atenuado en las tarjetas de Inicio (`0197454`)
- **Cambio:** `EditedImage` (`HeroStack.kt`) añade, si `dimPct > 0`, `drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = dimPct / 100f)) }` por fuera del desenfoque y de la escala. Es `rgb × (1 − atenuado)`, como el shader.
- **Prueba** `HomeScreenshotTest.editedImage_dimsLikeEngine`: un `ColorPainter` blanco con «Atenuar» al 50 % da rojo 127,5 ± 1 en el centro.
  - RED (con el arreglo apartado por `git stash`): `expected:<127.5> but was:<255.0>`.
  - GREEN: `HomeScreenshotTest` 5/0. Las 4 capturas no cambian porque la demo no tiene atenuado. El umbral sigue en 0,04 (`ReferenceCompare.kt:35`, sin tocar).

### 11. Documento de verificación (`c9493d8`)
- **Compilación:** `-P` con ruta absoluta (una relativa se resuelve contra `app/`).
- **Instalación:** `adb -s UWI749MFCMH6LN8H install -r …`.
- **Puntos 2 y 3:** el primer carrusel sale con «Bloqueo e inicio» y sin «se quedó sin fotos»; los carruseles distintos se prueban con un segundo carrusel «Uno distinto en cada una».
- **Puntos nuevos 15 a 17:** el widget no baja de 00:00 e Inicio dice «Al apagar la pantalla»; los carruseles conservan sus fotos al reiniciar; con «Cámara» entero, el cambio al desbloquear llega sin retraso.

## Suites completas

- **JVM:** `./gradlew :app:testDebugUnitTest`. BUILD SUCCESSFUL, `testDebugUnitTest` ejecutada (no UP-TO-DATE). 42 clases, **234 pruebas, 0 fallos, 0 errores y 0 omitidas** (XML de las 23:55:02). Las 12 nuevas:
  - Rotation +1, EngineController +1 (una sustituida por dos), WidgetUpdater +1, CreateViewModel +1;
  - ScreenProblems +3, HomeViewModel +1, Alerts +1;
  - MainActivity +1, ImportCopier +1 y HomeScreenshot +1.
- **Instrumentadas:** `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest`. «Starting 14 tests on papercliff_a16(AVD) - 16», BUILD SUCCESSFUL, **14/14** (XML de las 23:55:23).

## Comprobación a mano en el emulador (capturas en `rf-fotos/`)

1. `installDebug` solo en el emulador, permisos con `pm grant` y `CHANGE_LIVE_WALLPAPER` con «Home screen and lock screen» (`mWhich=3`).
2. Bienvenida, Permisos y «Con mis fotos»: álbum «Pictures» entero (4 fotos) y 1 min.
   - En el paso 3, **«Bloqueo e inicio» viene elegido** (`1-crear-paso3-destino.png`).
   - Tras «Crear y aplicar», Inicio no tiene barra en ninguna de las dos pestañas, así que no hay NO_ITEMS falso (`2-`, `3-`).
3. Con la app abierta hasta el vencimiento (23:36:20), Inicio pasa a «Al apagar la pantalla» sin tocar nada: llegó el Tick nuevo (`4a`, `4b`, y tras `e1ed9c4`, `5-despues-…`).
4. Widget añadido desde Ajustes.
   - Tras apagar y encender, cambió a las 23:41:19 y corre (00:01 a las 23:42:18).
   - Con la pantalla encendida, a las 23:43:14 (≈ 55 s después del vencimiento) **se queda en 00:00, sin negativos** (`7-widget-tras-vencer.png`).
5. Permiso retirado y vuelto a dar: lo descrito en los puntos 5 y 6.
6. `EXTRA_IMPORTED` ajeno y control positivo: lo descrito en el punto 7.
7. Segundo carrusel con 2 fotos.
   - En el paso 3 viene elegido **«Uno distinto en cada una»**, con «El inicio sigue con «Pictures»» (`13-segundo-carrusel-destino.png`).
   - Al crearlo, en «Mis carruseles» quedan «Pictures» con INICIO y «Nuevo carrusel» con BLOQUEO.
8. Giro, apagado y desbloqueo: mismo PID y búfer `crash` vacío; el carrusel pendiente cambió al apagar.
9. **Sin comprobar a mano:**
   - el atenuado en Inicio (lo cubre la prueba de píxeles);
   - un archivo compartido de más de 50 MB (lo cubre la prueba con el tope real);
   - la fuga del punto 9 (solo razonamiento).
10. Estado del emulador al terminar: la suite instrumentada desinstaló la app y el fondo volvió al del sistema. Dejé `screen_off_timeout=1800000`, `accelerometer_rotation=0` y `user_rotation=0`.

## Preocupaciones

1. **HyperOS, carrusel de álbum que se vacía.** `writeStaticLock` ya calcula el problema del bloqueo y avisa, como pide el hallazgo 5, pero el controlador solo emite `WriteStaticLock` si el bloqueo tiene `itemCount ≥ 1` (Resolución 15).
   - Si un carrusel de álbum se queda con 0 fotos y la configuración se recarga antes de un vencimiento, el bloqueo con foto fija nunca se evalúa: no hay aviso ni barra.
   - Con una lista de fotos borradas, o con un vencimiento pendiente, sí se detecta.
   - Arreglarlo cambia la Resolución 15 (emitirlo también con 0 fotos sin consumir `staleLock`), así que lo dejo para el controlador.
2. **Dos motores** (Android 14 o más, con motores separados para el bloqueo y el inicio): cada uno publica su propio mapa y gana el último. Ya pasaba con `problem` y con `pending`; en el emulador y en el POCO hay un solo motor real.
3. **NO_PERMISSION de toda la app** lo quita cualquier carga sin `SecurityException` de una pantalla con carrusel o foto. Si una pantalla solo tiene fotos importadas (`file://`, no necesitan permiso) y la otra un álbum, mientras falte el permiso el aviso puede volver a publicarse en cada ciclo: mismo id, importancia baja, sin sonido. Es un caso raro.
4. **«Al apagar la pantalla» en cualquier cambio pendiente**, como pide la Resolución 19 y la línea de Inicio del ruling. Con la app abierta, un inicio vencido **sin** «Esperar» también sale como pendiente, aunque cambiará al volver al escritorio, no necesariamente al apagar. Antes casi no se veía; con el Tick nuevo, sí.
5. **TalkBack en el widget:** el `Chronometer` parado en 00:00 tiene la descripción «N seconds» (sale de la base). Ya venía de la T19.
6. **`MainActivity` en API 29 a 32:** leer los extras de un intent ajeno con un `Parcelable` desconocido puede lanzar al deshacer el paquete, y la actividad es exportada. Desde API 33 los paquetes se leen por clave. Es fuera de este hallazgo; lo anoto por si se quiere un `runCatching`.
7. **Archivos del controlador que no toqué:**
   - `restricciones-globales.md` sigue diciendo DISTINCT por defecto sin la excepción del Ruling 4 (la copia del plan sí la tiene).
   - El punto 18 de `task-11-resoluciones.md` describe la R11 vieja.
8. **Dos arreglos fuera de la lista**, `e1ed9c4` y `de0def9`, que salieron en el emulador como consecuencia directa de los puntos 3 y 5. Conviene que la re-revisión los mire.
