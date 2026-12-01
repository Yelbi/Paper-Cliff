# Tarea 15: Inicio (informe)

Commit 477a84b «Inicio: fondo actual, cola, cuenta atrás, disparadores y carruseles».

## Implementado
- ui/home: HomeUiState.kt (tipos + `HomeInputs` + `buildHomeUi` puro), HomeViewModel.kt, HomeScreen.kt (`HomeRoute`, `HomeScreen`, `HomeActions`, cabecera, selector, barras de aviso, tarjeta de batería, recuadro «Crea tu primer carrusel»), HeroStack.kt (hero, siguiente, después, `EditedImage`, fundido de 1,1 s), CountdownBlock.kt, CarouselCard.kt, MyCarousels.kt.
- Shell: `LocalToasts` (Toasts.kt), `ToastState` creado en `Shell` con `ToastHost` (100 dp con barra, 28 dp sin ella), `Route.Home -> HomeRoute`.
- Textos en strings.xml. `CarouselRepository.resetClock(ids, at = now)`: parámetro nuevo con valor por defecto.
- Pruebas: DemoState.kt (+ `demoPainter`), HomeViewModelTest (7), HomeScreenshotTest (4), demo/*.webp.

## Pruebas
- `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.home.*"`: 11 superadas. Suite JVM completa: 147 pruebas, 0 fallos.
- Diferencia de las capturas (réplica propia en Python del comparador; el umbral es 0,04): bloqueo-claro 0,0062, bloqueo-oscuro 0,0058, inicio-claro 0,0044, inicio-oscuro 0,0038.
- RED: con `ui/home` apartado, `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.home.*"` -> `e: PaperCliffRoot.kt:30:30 Unresolved reference 'home'` ... `BUILD FAILED` (esperado: no compila). Nota honesta: la implementación estaba escrita antes del RED; lo hice apartando el paquete.
- GREEN: mismo comando, 11/11.

## Interpretaciones y desviaciones
- HomeUiState lleva dos campos más, `lockDate` y `lockTime`, para el reloj del hero (el brief no los lista y el reloj depende del reloj del demo).
- La cifra de batería se pasa a `buildHomeUi(batteryPct = 0.0)`; las capturas usan 0,6. Con 0 sale «≈ 0,0 %».
- Pausa: guarda `pausedRemainingSec`; al reanudar, `resetClock(at = now - (intervalo - restante))` para el carrusel de la pantalla elegida y reinicio completo para el de la otra pantalla. Pausa y reanudación llaman a `engine.reload()`.
- `NoItems` sale de `EngineStatus.problem == NO_ITEMS`; `PendingScreenOff` de `target in EngineStatus.pending` (y no pausado). No dibuja barra: solo sustituye los dígitos por «Al apagar la pantalla» (28 sp).
- `NotActive` va primero en la prioridad de avisos; el estado inicial es «activo» para no parpadear.
- El reloj de 1 s solo corre con la pantalla visible: `stateIn(WhileSubscribed(5 s))` y la interfaz recoge con `collectAsStateWithLifecycle`. `ticks` es un parámetro del modelo (las pruebas lo mueven a mano).
- demoUi llama a `buildHomeUi` con `wallpaperActive = true`; la prueba de capturas pone `BottomBar` debajo (como en la app).
- Las miniaturas de demo tienen el trozo EXIF del WebP quitado (sin perder imagen) porque Robolectric/Skia imprimía «Tiff header had invalid endian marker» por cada decodificación. Ese mismo ruido ya existía en las pruebas de bienvenida (webp de res/).
- Se usa `sg()` de ui/onboarding (internal) como estilo de texto.
- Regla de segmentos y chips: alto visual del prototipo (34 y 36 dp), como PcChip/Segmented; sí tienen 48 dp táctiles el botón «+», «Editar», «Activar», pausa y siguiente (54).

## Ficheros
Ver `git show --stat 477a84b`. HomeViewModel ~150 líneas, HomeScreen ~230.

## Pendiente o riesgos
- `toggleTrigger` guarda con `carousels.save`: si el carrusel es de un álbum y el permiso se revocó, `save` lanza `SecurityException` y el `launch` hundiría la app. No lo capturé (mismo criterio que la Tarea 8: se propaga).
- Sin carruseles asignados pero con carruseles existentes, el hero queda vacío con la cuenta atrás oculta.
- `.superpowers/.../progress.md` figura modificado y no es mío; no se commiteó.

## Ronda de arreglos 1
- I1: `toggleTrigger` y `pickCarousel` capturan `SecurityException` y muestran el aviso «Paper Cliff no puede ver tus fotos» (no se llama a `engine.reload()` si falla). `togglePause` no toca la galería: sin cambios. Pruebas nuevas con `FakeMediaRepository.itemsError` y carruseles de álbum: `toggleTrigger_withoutPermission_toastsInsteadOfCrashing`, `pickCarousel_withoutPermission_toastsInsteadOfCrashing` (comprueba también que la asignación no cambia).
- I2: chips y selector Bloqueo/Inicio con área táctil de 48 dp (Box externo `heightIn(min = 48.dp)`, visual interior igual: 36 y 34; pista de 40 dibujada detrás). El selector conserva la altura de la fila (offset y margen compensados). En los chips, la separación vertical visual entre filas pasa de 8 a 12 dp (queda bajo el pliegue, no sale en las capturas).
- I3: `Banner.NoPermission` (tras NotActive, antes de NoItems), texto «Paper Cliff no puede ver tus fotos» y botón «Abrir ajustes» (`perm_open_settings`) que abre `ACTION_APPLICATION_DETAILS_SETTINGS` (`HomeActions.onAppSettings`). Prueba `noPermission_showsBanner`.
- Comando: `./gradlew :app:testDebugUnitTest --offline` -> BUILD SUCCESSFUL, 150 pruebas, 0 fallos (HomeViewModelTest 10, HomeScreenshotTest 4).
- Capturas (réplica propia del comparador, umbral 0,04): bloqueo-claro 0,0062, bloqueo-oscuro 0,0058, inicio-claro 0,0044, inicio-oscuro 0,0038 (ver salida del comando de abajo si cambian).
