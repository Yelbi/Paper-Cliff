# Informe Tarea 17: Vista previa, Aplicar e importar desde otras apps

Estado: **DONE_WITH_CONCERNS** (las preocupaciones son de diseño y alcance, no fallos: ver el final).
Commit: `682734d Vista previa con edición, Aplicar e importar desde otras apps` (19 archivos, +1378 −14). BASE `00b7889`.

## Qué hice

- **`ui/preview/PreviewViewModel.kt`**: `PreviewTool`, `ApplyTarget`, `PreviewUi` (tal cual el brief), `PreviewMock` y `PreviewViewModel`.
  - Al abrir lee una vez la edición guardada, los carruseles de bloqueo e inicio y la rotación del bloqueo. Herramienta por defecto «Filtros», destino «Ambas», «Añadir también» activado.
  - `pan(dx, dy)`: las fracciones son del **ancho** de la vista en los dos ejes, como `pvMove` (100 / ancho × 1,6 por píxel = 160 × fracción), y se limitan a [0, 100]. `setZoom` 100–200, `setBlur` 0–24, `setDim` 0–60.
  - `keepLabel`/`keepEnabled`: carrusel del inicio si el destino es HOME y, si no, el del bloqueo. Se desactiva con un carrusel de álbum entero o sin carrusel. `keep` = lo que pidió el usuario y además activado; `toggleKeep` no hace nada si está desactivado.
  - `suspend fun apply(): String`: espera a la carga, guarda la edición (con el atenuado), `applyMedia(media, pantallas, keep)`, `engineHub.reload()` y devuelve el aviso.
  - Además: `closeApply()`, y `confirmApply()` (lo que llama la pantalla). Este último ejecuta `apply()` en `viewModelScope`, evita la doble pulsación y manda el aviso a `done`. Con `SecurityException` (carrusel de álbum sin permiso) envía «Paper Cliff no puede ver tus fotos» a `toasts` (nota 6). Mismo patrón de canales que Crear.
  - `mock`: hora y fecha del bloqueo (`lockDateLong(hoy)`, `clockLabel(ahora)`) y la tarjeta del inicio con el carrusel del bloqueo y su cuenta atrás. Se recalcula cada segundo con `everySecond()` de Inicio (pasa de `private` a `internal`).
- **`ui/preview/GlPreviewView.kt`**: `PreviewSpec`, `LocalPreviewSurface` (por defecto un `AndroidView` con `GlPreviewView`) y `GlPreviewView`. Es un `TextureView` con su propio `HandlerThread`, su `EglCore`, `WindowSurface` y `WallpaperRenderer`.
  - Decodifica con el `BitmapLoader` del motor: la foto entera, región `0..1`, a tamaño de cubrir la vista sin ampliar, en sRGB, con el tope de 24 MP y el OOM tratado como `IOException`. Se hace en el hilo de la vista previa (`runBlocking`), nunca en el principal, y una vez por foto y tamaño.
  - Recorta en la GPU con `visibleSourceRect`.
  - El desenfoque usa el `BlurCache` del motor (1/4 de tamaño, sigma/4, LRU de 2) con sigma = `blurSigmaPx(px, anchoVista) / (cover × zoom/100 × 1,06)` (nota 2). El filtro son los mismos `steps()` y el atenuado `dimPct/100`.
  - Un solo dibujo pendiente (`AtomicBoolean`): con gestos rápidos solo se dibuja el último estado.
  - `GLException`, EGL o `SecurityException` se anotan y no tumban nada.
  - Ciclo de vida: `onSurfaceTextureDestroyed` suelta la superficie EGL en su hilo antes de la `SurfaceTexture` y devuelve `false`. Si el hilo ya terminó, suelta la textura en el principal. `release()` (el `onRelease` del `AndroidView`) suelta superficie, renderizador y contexto en su hilo y hace `quitSafely()`.
- **`PreviewScreen.kt`** (`PreviewActions`, `PreviewRoute`, `PreviewScreen`, barra superior), **`LockMock.kt`**, **`HomeMock.kt`**, **`ToolSheet.kt`**, **`ApplySheet.kt`**: la disposición del prototipo con el cambio (f): Encuadre, Filtros y Desenfoque con Atenuar.
  - La foto ocupa toda la pantalla, también detrás de la barra de estado, como el fondo real. Los iconos de la barra de estado pasan a blanco mientras se ve la pantalla y se restauran al salir.
  - Las posiciones del prototipo cuentan desde debajo de sus 36 dp de barra: `max(36 dp, inset)` arriba y `bottomPad(30 dp)` abajo.
  - Arrastre solo con la herramienta Encuadre.
  - La hoja de herramientas se pliega con el asa y, plegada, aparecen linterna y cámara (bloqueo) o el *dock* y la barra (inicio).
  - «Aplicar en» va dentro de la pantalla, con un velo que la cierra; Atrás también la cierra.
- **`share/ImportCopier.kt`**: copia cada URI cuyo `getType` empiece por `image/` a `filesDir/imported/<uuid>.<ext>` y devuelve `file://…`.
  - La extensión sale de `MimeTypeMap` (o `img`), nunca del texto que manda la otra app, para evitar rutas manipuladas.
  - Lo ilegible o sin permiso se salta y se borra la copia a medias.
- **`share/ImportActivity.kt`** (sin interfaz, tema translúcido): `SEND`/`SEND_MULTIPLE`, copia y abre `MainActivity` con `EXTRA_IMPORTED`. Usa `NEW_TASK | CLEAR_TOP | SINGLE_TOP`, para que con la app abierta llegue por `onNewIntent`.
- **`AndroidManifest.xml`**: `ImportActivity` exportada con `SEND` y `SEND_MULTIPLE` para `image/*`.
- **`MainActivity.kt`**: en `onCreate` (solo si no se está recreando) y en `onNewIntent` manda las claves a un `Channel` CONFLATED.
- **`PaperCliffRoot.kt`**:
  - `Shell` las recoge: una abre `Route.Preview(media, Route.Home)` y varias abren `Route.Create(preselected = …)`. Se ignoran si la ruta inicial es Incompatible.
  - Se sustituye el marcador de `Route.Preview` por `PreviewRoute`. Al aplicar se hace `nav.tab(Route.Home)`.
  - `statusBarsPadding` pasa a aplicarse por ruta, salvo en la vista previa. La pantalla de carga lo conserva.
- **`PrimaryButton.kt`**: parámetro `textSize = 17.sp`; la vista previa usa 16 sp, como el prototipo.
- **`ScreenshotRule.kt`** (pruebas): parámetro `top: Dp = 36.dp`; la vista previa usa 0 porque llega hasta arriba.
- **`strings.xml`**: 19 textos nuevos.

## Pruebas y resultados

- Comando del brief: 15 pruebas, 15 en verde.
  - `PreviewViewModelTest`: 7.
  - `ImportCopierTest`: 2. Un `ContentProvider` de pruebas registrado con `Robolectric.setupContentProvider` sirve `image/png` y `application/pdf`. Comprueba que la copia tiene el mismo contenido y que queda en `filesDir/imported`.
  - `PreviewScreenshotTest`: 6.
- Pruebas que van algo más allá del boceto del brief:
  - `apply_both_keep` comprueba además que la foto entra en el carrusel y que hay exactamente un `reload`.
  - `apply_lock_temp` comprueba que no entra.
  - `pan_isClamped` comprueba la pista «Arrastra…» con zoom 150.
  - `keep_disabledForWholeAlbumCarousel` comprueba la etiqueta con el nombre.
- Diferencia de las capturas (mismo algoritmo que `ReferenceCompare`; umbral 0,04, sin tocar):

  | Captura | Diferencia |
  |---|---|
  | vista-previa-bloqueo-claro | 0,0046 |
  | vista-previa-bloqueo-oscuro | 0,0036 |
  | vista-previa-inicio-claro | 0,0049 |
  | vista-previa-inicio-oscuro | 0,0038 |
  | aplicar-claro | 0,0021 |
  | aplicar-oscuro | 0,0015 |

  - En la primera pasada, ya en verde, daban 1,41 / 1,31 / 0,64 / 0,55 / 1,09 / 0,92 %. Arreglé la pantalla, no el umbral:
    - El reloj de 118 sp salía 7 px a la izquierda. Al centrar, Chrome cuenta el espaciado negativo de la última cifra y Android no, así que lo desplazo medio espaciado.
    - Los iconos de las herramientas tenían caja alta en Robolectric (nota 8), así que llevan `fixedLine(22.sp)`.
    - Las filas de «Aplicar en» miden 61 (60 de `min-height` más 1 de borde en CSS).
    - Los botones van a 16 sp.
- Suite JVM completa, una vez antes del commit: `./gradlew :app:testDebugUnitTest` dio BUILD SUCCESSFUL con 181 pruebas, 0 fallos y 0 errores (166 + 15).
  - Las 12 líneas «Tiff header had invalid endian marker» de la salida son de capturas anteriores (minor de la Tarea 14). Las mías no producen ninguna (`t17-green.log` tiene 0).
- Compilación sin avisos: había uno por el `Slider(value, …)` obsoleto de material3 1.5. Ahora uso `SliderState`, igual que hace por dentro esa versión.

## TDD

- **RED**: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.preview.*" --tests "com.papercliff.app.share.*"` (log en `t17-red.log`) da `compileDebugUnitTestKotlin FAILED` con `Unresolved reference 'ImportCopier'`, `'PreviewUi'`, `'PreviewTool'`, `'ApplyTarget'`, `'PreviewSpec'`, `'LocalPreviewSurface'`, `'PreviewScreen'` y `No parameter with name 'top' found`. Era lo esperado: el brief dice «no compila» y aún no existía nada.
- **GREEN**: el mismo comando (log en `t17-green.log`) da BUILD SUCCESSFUL, con `PreviewScreenshotTest tests="6"`, `PreviewViewModelTest tests="7"` e `ImportCopierTest tests="2"`, todos con `failures="0" errors="0"`. El primer intento falló al compilar por un `/*` dentro de un KDoc (`image/*` abre un comentario anidado en Kotlin) y lo reescribí.

## Comprobación a mano en el emulador

Fotos y capturas en `.superpowers/sdd/2026-11-30-fase1-nucleo/t17-fotos/`. Todos los comandos llevan `adb -s emulator-5554` o `ANDROID_SERIAL=emulator-5554`.

**Teléfono:** el POCO (`UWI749MFCMH6LN8H`) apareció conectado en `adb devices`, una consulta del servidor adb en el ordenador que no envía nada al teléfono. No le mandé ninguna orden, e `installDebug` dice «Installed on 1 device» (papercliff_a16).

Preparación:
1. `ANDROID_SERIAL=emulator-5554 ./gradlew :app:installDebug`.
2. `push` de `t12-fotos/foto{1,2,3}.jpg`, `scan_volume`, `pm grant … READ_MEDIA_IMAGES`.
3. Semilla `am broadcast -n com.papercliff.app/.debug.DebugSeedReceiver --ei n 3 --ei interval 60 --ez wait false`, que crea «Prueba» con destino BOTH y 60 min para que no cambie durante la prueba.
4. `push` de `t17-fotos/compartida.jpg` (1800×2400, hecha con PIL) y `scan_volume`.
5. `CHANGE_LIVE_WALLPAPER` y, con `uiautomator dump` e `input tap`, «Set wallpaper» y después «Home screen and lock screen» (`mWhich=3`).

**Compartir desde Archivos** (`com.google.android.documentsui`): Pictures, pulsación larga en `compartida.jpg`, Share. «Paper Cliff» aparece en la hoja de compartir; al tocarlo, logcat muestra:
```
START … act=android.intent.action.SEND typ=image/jpeg … cmp=com.papercliff.app/.share.ImportActivity …
START … flg=0x34000000 cmp=com.papercliff.app/.MainActivity (has extras) …
Displayed com.papercliff.app/.MainActivity
```
Se abre la vista previa: atrás, Bloqueo/Inicio, las tres herramientas, los 6 filtros y «Aplicar fondo». Captura `1-vista-previa-abierta.png`: la foto llega hasta arriba y los iconos de estado salen en blanco.

**Noche con atenuado del 30 %:** tocar «Noche», luego Desenfoque y tocar a la mitad del deslizador Atenuar; `uiautomator` lee `30 %` (`2-noche-30-hoja.png`). Después plegar con el asa (`3-vista-previa-plegada.png`).
- «Aplicar fondo» abre «Aplicar en» con «Ambas pantallas» marcada y «Añadir también a «Prueba»» activado (`4-aplicar-en.png`).
- Al pulsar «Aplicar», el `uiautomator dump` lee el aviso «Aplicado en bloqueo e inicio y añadido al carrusel». La app vuelve a Inicio con la foto como «AHORA» y «02 / 04» (entró en el carrusel) y la cuenta atrás reiniciada a 59:58 (`5-tras-aplicar.png`).
- `KEYCODE_HOME` y captura del escritorio con el fondo (`6-fondo-inicio.png`).

**Comparación** de `3-vista-previa-plegada.png` con `6-fondo-inicio.png`, a 1080×2400, en las franjas que no tapan ni la maqueta ni el lanzador:
```
franja y 420-600:   diferencia media 0.001, máx 1 (de 255), píxeles con algún canal > 2: 0.000 %
franja y 1000-1500: diferencia media 0.005, máx 1,                                        0.000 %
color medio  vista previa [64.1 34.3 48.5] = fondo [64.1 34.3 48.5]  (sin editar [154.4 79.9 115.6])
             vista previa [85.1 83.2 40.1] = fondo [85.1 83.2 40.1]  (sin editar [183.5 177.3 69.6])
```
La vista previa y el fondo aplicado son iguales píxel a píxel (como mucho 1 nivel).

En la pantalla de bloqueo (`7-fondo-bloqueo.png`) la imagen es la misma multiplicada por 0,80 en los tres canales: 0,796 / 0,801 / 0,809, con una desviación de 0,01 o menos y un resto de 0,2 niveles. Es el velo del 20 % que SystemUI pone sobre el fondo en el bloqueo, no el renderizador.

**Más comprobaciones en el emulador:**
- **Varias fotos con la app abierta.** Seleccioné compartida y foto1, «Sharing 2 images» y Paper Cliff. logcat muestra `act=android.intent.action.SEND_MULTIPLE … clip={image/jpeg 2 items…}` y `START … MainActivity … result code=2` (entregado arriba, es decir, `onNewIntent`). Se abre Crear, paso 1, con «Foto 1, posición 1», «Foto 2, posición 2» y «2 seleccionados» (`8-varias-crear.png`).
- **Encuadre y desenfoque.** Tocando el deslizador sale `150 %` y «Arrastra la imagen para encuadrar.»; el arrastre mueve la foto en el sentido del dedo; Desenfoque a `6 px` se ve desenfocado y ampliado ×1,06 (`10a`/`10b`/`10c-*.png`). También probé los deslizadores después de pasar a `SliderState`: `30 %` con un toque y `20 px` arrastrando (`11-deslizadores-sliderstate.png`).
- **Edición no destructiva.** Atrás sin aplicar y vuelta a abrir: `100 %`, no se guardó nada.
- **Registro.** El Atrás del sistema y el de la pantalla no dejan errores. logcat del proceso: ningún `E/` de Paper Cliff, ninguna caída, ningún «dead thread». Solo `E EGL_emulation: eglQueryContext 32c0 EGL_BAD_ATTRIBUTE` en el hilo principal al abrir la vista previa. Es una consulta de `EGL_PROTECTED_CONTENT_EXT` que el EGL del emulador no admite (el hilo principal tiene actual el contexto del motor, que vive en el mismo proceso); es inocuo.

## Archivos

- **Nuevos**:
  - `app/src/main/kotlin/com/papercliff/app/ui/preview/{PreviewScreen, PreviewViewModel, GlPreviewView, LockMock, HomeMock, ToolSheet, ApplySheet}.kt`
  - `app/src/main/kotlin/com/papercliff/app/share/{ImportActivity, ImportCopier}.kt`
  - `app/src/test/kotlin/com/papercliff/app/ui/preview/{PreviewViewModelTest, PreviewScreenshotTest}.kt`
  - `app/src/test/kotlin/com/papercliff/app/share/ImportCopierTest.kt`
- **Modificados**: `AndroidManifest.xml`, `MainActivity.kt`, `ui/PaperCliffRoot.kt`, `ui/components/PrimaryButton.kt` (`textSize`), `ui/home/HomeViewModel.kt` (`everySecond` pasa a `internal`), `res/values/strings.xml` y `test/.../testing/ScreenshotRule.kt` (`top`).
- **Sin commit** (ignorados por git): `progress.md` (cambio del controlador, sin tocar) y los logs `t17-{red,green,all,install}.log`.

## Autorrevisión

- **Brief y notas.**
  - Brief: todo cubierto.
  - Nota 1–2: decodificación del motor, foto entera a tamaño de cubrir, recorte en la GPU, sigma ÷ (cover × s), mismos `steps` y atenuado, sRGB.
  - Nota 3: `apply()` hace guardar, `applyMedia` y `reload`.
  - Nota 4: clave UUID en `rememberSaveable`.
  - Nota 5: márgenes. Arriba `max(36, inset)`, abajo `bottomPad`; el `ToastHost` de la raíz usa 28 dp en esta ruta (rama `else`) y el aviso de «aplicado» sale en Inicio a 100 dp.
  - Nota 6: `SecurityException`.
  - Nota 7: zonas de 48 dp: atrás 48, opciones Bloqueo/Inicio 48, asa 48 (se ve 26), herramientas 60, miniaturas de 52 de ancho, filas de 61 y 66, botones de 54 y 56, deslizadores de 48. Lo decorativo, mudo: las maquetas con `clearAndSetSemantics` y, con «Aplicar en» abierta, toda la pantalla de debajo.
  - Nota 8: capturas con NATIVE y w412dp; umbral sin tocar.
  - Nota 9: solo el emulador.
- **GL**: un hilo y un contexto por vista. La superficie se suelta antes que la `SurfaceTexture`. `release` en su hilo con `quitSafely`. Sin decodificar en el hilo principal. Las excepciones de dibujo y decodificación se capturan, porque una excepción sin capturar en el `HandlerThread` cerraría la app.
- **Importar**: solo `image/*` según `getType` (no según el tipo del intent), con la extensión de la tabla del sistema. Sin permiso o con un flujo roto se salta. Sin permiso de fotos no hay caída: `ImportCopier` no lo necesita, y `apply` captura la `SecurityException`.
- **Arreglado en la revisión**: aviso de `Slider` obsoleto (ahora `SliderState`); comentario `shortcut` de la cuenta atrás más preciso; fidelidad de las capturas (reloj, iconos, filas, 16 sp).

## Interpretaciones y preocupaciones

1. **«Aplicar en» va dentro de la pantalla, no con `PcSheet`** (que es un `Dialog`). Con un `Dialog` hay dos raíces y `onRoot().captureToImage()` de `ScreenshotRule` no puede capturar el velo sobre la vista previa. Además el prototipo la dibuja dentro de la pantalla. Lo de debajo se oculta a TalkBack y Atrás la cierra.
2. **Pantalla completa detrás de la barra de estado.**
   - Cambio en `PaperCliffRoot`: `statusBarsPadding` por ruta, salvo en la vista previa. Sin esto la vista mide menos que la pantalla y el recorte por cubrir no sería el del fondo, porque la foto se desplazaría.
   - Los iconos de estado van en blanco mientras se ve la pantalla (como el `sbColor` del prototipo).
3. **`PreviewMock`** es una clase de datos fuera del brief.
   - La tarjeta del inicio enseña el carrusel del **bloqueo**, como `carShort` del prototipo y como el widget (spec §6.9).
   - La cuenta atrás lee la rotación al abrir y no tiene en cuenta la pausa ni «Esperar». Está marcado como `shortcut`.
4. **Sin carrusel**, la fila «Añadir también» usa el texto nuevo «Añadir también al carrusel» (desactivada). El prototipo siempre tenía uno.
5. **Al aplicar** se vuelve a Inicio con `tab(Home)`, como hace Crear. El prototipo además cambiaba la pestaña Bloqueo/Inicio de Inicio a la pantalla aplicada; no lo hice.
6. **Desplazamiento.**
   - El vertical también se mide con el ancho, como `pvMove`.
   - El brief da una API incremental: al pasar el límite y volver, la foto responde enseguida. En el prototipo, que es absoluto desde el inicio del arrastre, había que volver a cruzar el límite.
   - Arrastrar no tiene alternativa accesible para TalkBack (el prototipo tampoco); el zoom sí.
7. **Carrera al abrir.** La edición guardada llega unos milisegundos después de abrir y sustituye a lo que hubiera. `apply()` espera a la carga, pero un gesto en esos primeros milisegundos se perdería. No lo protegí.
8. **ViewModel por ruta** con UUID (como Crear), no con «foto + origen». Así, abrir otra vez la misma foto empieza desde su edición guardada. Los modelos viejos siguen en la actividad (es el mismo minor diferido de Crear).
9. **Importar.**
   - Si la app está en la bienvenida, la vista previa se apila encima.
   - Si no se pudo importar nada, `ImportActivity` termina sin avisar.
   - Las copias no tienen tope de tamaño y nunca se limpian.
   - Cada vez que se comparte es una copia nueva, con clave nueva y sin la edición de la anterior.
10. **Lo que ves es lo que queda, con dos excepciones.**
    - (a) «Desenfocar en el inicio» (`blurOnHome`) no se refleja en el modo Inicio de la vista previa. `PreviewSpec` solo lleva foto y edición, así que el inicio aplicado se verá más desenfocado que la vista previa. **Preocupación para el controlador.**
    - (b) Con zoom por encima de 100, la vista previa amplía la foto entera a tamaño de cubrir (lo pide la nota 2) y se ve algo más blanda que el fondo, que decodifica la región visible a resolución de pantalla. Color, recorte, filtro, atenuado y desenfoque coinciden.
11. **Fuera de esta tarea (observación).** La tarjeta grande de Inicio (`EditedImage`, Tarea 15) no dibuja `dimPct`. Tras aplicar Noche con 30 %, Inicio la enseña más clara que el fondo real. Lo vi en `5-tras-aplicar.png`.
12. **Deslizadores.**
    - Uso el `Slider` de Material 3 con los colores `acc`/`off`; no se parece a `<input type=range>` y no sale en ninguna captura de referencia.
    - En Desenfoque, dos deslizadores de 48 más 16 de separación miden 112. La zona tiene `heightIn(min = 108)`, así que la hoja crece 4 dp con esa herramienta.
13. **Fidelidad.**
    - Desplazo el reloj grande +3,54 dp (medio espaciado de −0,06 em) para centrarlo como Chrome.
    - Sin el desenfoque de fondo del cristal (ruling de la Tarea 13) y sin la sombra de la hoja.
    - «PAPER CLIFF» sale 2 px más ancho que en Chrome (JetBrains Mono Medium, minor de la Tarea 2).
14. **Cambios en piezas compartidas**, que no rompen nada (181/181):
    - `PrimaryButton(textSize)`.
    - `ScreenshotRule.matches(top)`.
    - `everySecond` pasa a `internal`.

## Ronda de arreglos 1

Commit: `0f3277a Vista previa: un modelo por ruta, lo compartido no se reabre desde Recientes y el inicio con su desenfoque` (8 archivos, +118 −14). BASE `9f41299`. `CLAUDE.md`, `fase0-resultados.md` y `progress.md` sin tocar.

### Qué cambió
- **I1. Modelo viejo al apilar dos rutas del mismo tipo.**
  - En `Shell` (`PaperCliffRoot.kt`), el `when (route)` va dentro de `key(route) { … }`. Cada instancia de ruta tiene su propia composición: un `rememberSaveable` y un UUID nuevos, y con ellos un `ViewModel` nuevo. De `Preview(A)` a `Preview(B)` se ve B; lo mismo de un Crear a otro con fotos preseleccionadas.
  - Volver con Atrás a una ruta ya abierta también la empieza de nuevo (desde la edición guardada), igual que las demás pantallas.
- **I2. Volver desde Recientes reabría la importación.**
  - `MainActivity.kt` tiene una función nueva `internal fun importedKeys(i: Intent): List<MediaKey>?`. Devuelve `null` si el intent lleva `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`; si no, las claves de `EXTRA_IMPORTED`.
  - `takeImports` la usa tanto en `onCreate` como en `onNewIntent`.
- **G3. «Desenfocar en el inicio» en el modo Inicio.**
  - `HOME_BLUR_PX` y `blurPx(e, homeBlur)` salen del `companion`/`private` de `FrameSource` a funciones `internal` del mismo archivo. El motor (`FrameSource`) y la vista previa llaman a las mismas; no hay copia.
  - `PreviewUi` tiene un campo nuevo `spec: PreviewSpec` (lo que dibuja la superficie), con `PreviewSpec(media, edit)` por defecto.
  - El modelo lo calcula en `derived()`. En el modo Inicio usa `edit.copy(blurPx = blurPx(edit, home?.blurOnHome == true))`, con el carrusel del inicio que ya leía al abrir. En el bloqueo usa la edición tal cual.
  - `PreviewScreen` pasa `ui.spec` a la superficie. Como `GlPreviewView` decide «desenfocado» y el ×1,06 con el `blurPx` de la spec, el zoom sigue al desenfoque efectivo, igual que en el motor.
  - Los deslizadores y `apply()` siguen con la edición propia de la foto.

### Pruebas nuevas
- `ui/PaperCliffRootTest.importWhilePreviewOpen_showsNewPhoto` (I1). Dibuja `PaperCliffRoot` con un canal de importaciones y una superficie de pruebas que escribe la clave de la foto. Envía `demo:1045`, espera a verla, envía `demo:1050`, la espera y comprueba que `demo:1045` ya no está.
- `MainActivityTest.importedKeys_notAgainFromRecents` (I2): un intent compartido da las claves; el mismo con `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY` da `null`.
- `PreviewViewModelTest.homeMode_showsHomeBlur` (G3), con el carrusel del inicio con `blurOnHome`:
  - En el bloqueo, `spec.edit.blurPx == 0`.
  - En el modo Inicio, `12`, mientras `ui.edit.blurPx` sigue en `0`.
  - Con `setBlur(20)`, `20`.

### TDD
- **RED I1**: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.PaperCliffRootTest"` (`t17-r1-red-i1.log`) da `importWhilePreviewOpen_showsNewPhoto FAILED`, con `ComposeTimeoutException: Condition still not satisfied after 5000 ms` en `PaperCliffRootTest.kt:48`. Esa línea es la espera de `demo:1050`: la primera foto sí se ve y la segunda no, que es justo el fallo.
- **RED G3 e I2**: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.preview.PreviewViewModelTest" --tests "com.papercliff.app.MainActivityTest"` (`t17-r1-red.log`) da `compileDebugUnitTestKotlin FAILED` con `Unresolved reference 'importedKeys'` (×2) y `Unresolved reference 'spec'` (×3).
- **GREEN**: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.preview.*" --tests "com.papercliff.app.share.*" --tests "com.papercliff.app.ui.PaperCliffRootTest" --tests "com.papercliff.app.MainActivityTest" --tests "com.papercliff.app.ui.create.*"` (`t17-r1-green.log`) da BUILD SUCCESSFUL sin avisos de compilación. Todas con `failures="0" errors="0"`:

  | Clase | Pruebas |
  |---|---|
  | PreviewScreenshotTest | 6 |
  | PreviewViewModelTest | 8 |
  | ImportCopierTest | 2 |
  | PaperCliffRootTest | 1 |
  | MainActivityTest | 1 |
  | CreateScreenshotTest | 6 |
  | CreateViewModelTest | 10 |

  Las capturas de la vista previa no cambian: 0,0046 / 0,0036 / 0,0049 / 0,0038 / 0,0021 / 0,0015.
- **Suite JVM**: `./gradlew :app:testDebugUnitTest` (`t17-r1-all.log`) da BUILD SUCCESSFUL, con 184 pruebas, 0 fallos y 0 errores (181 + 3).

### Emulador (`emulator-5554`; al POCO no se le mandó nada; `installDebug`: «Installed on 1 device»)

Capturas en `t17-fotos/r1-*.png`.

- **I1, antes del arreglo (682734d).**
  - Compartí `compartida.jpg` desde Archivos y se abrió su vista previa. Pulsé Inicio del sistema y compartí `foto3.jpg`. logcat: `START … MainActivity (has extras) … result code=2` (entregado arriba).
  - Se seguía viendo `compartida.jpg` (`r1-i1-antes-A.png` y `r1-i1-antes-B.png`, idénticas).
- **I1, después (0f3277a).**
  - Mismos pasos y el mismo `result code=2`, pero ahora se ve `foto3.jpg`: las tres barras, con sus miniaturas (`r1-i1-despues-B.png`).
  - Atrás vuelve a la vista previa de `compartida.jpg` (`r1-i1-despues-atras.png`).
- **I2, antes del arreglo.**
  - Quité la tarea de Paper Cliff de Recientes y compartí `compartida.jpg` con la app cerrada. La tarea nueva tiene `baseIntent=Intent { flg=0x34000000 cmp=com.papercliff.app/.MainActivity }` en `dumpsys activity recents`.
  - Salí con Atrás ×2 («MainActivity vivas: 0»), fui a Recientes y toqué la tarjeta de Paper Cliff.
  - logcat: `START u0 {flg=0x34100000 … cmp=com.papercliff.app/.MainActivity (has extras)}`. 0x00100000 es `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`.
  - Se abrió otra vez la vista previa: «Aplicar fondo» en pantalla (`r1-i2-antes-recientes.png`).
- **I2, después.** Mismos pasos y el mismo `flg=0x34100000 … (has extras)`, pero se abre Inicio («Paper Cliff», «Bloqueo», «EN CURSO»), sin vista previa (`r1-i2-despues-recientes.png`).
- **G3, en el emulador.**
  - En Inicio, «Editar», paso 3, «Desenfocar en el inicio» y «Guardar» sobre el carrusel «Prueba», que está en bloqueo e inicio.
  - Abrí la vista previa de la foto actual en modo Inicio (`r1-g3-vista-previa-inicio.png`): la barra blanca de `foto1` sale desenfocada, mientras el deslizador de Desenfoque sigue en `0 px`.
  - El escritorio del sistema (`r1-g3-fondo-inicio.png`) se ve igual. Franja y 1250–1480, que incluye el borde desenfocado: diferencia media 0,262, máxima 4 niveles de 255, y un 2,4 % de píxeles con algún canal a más de 2. La pequeña diferencia viene de que el motor desenfoca la región visible a tamaño de pantalla y la vista previa la foto entera a tamaño de cubrir, las dos a 1/4.

### Preocupaciones de la ronda
- Con `key(route)`, volver con Atrás a una vista previa ya abierta empieza de nuevo desde la edición guardada; lo no aplicado se pierde, como al reabrirla. Los modelos de las rutas abandonadas siguen en la actividad (es el minor ya diferido de Crear).
- `PreviewUi.spec` tiene un valor por defecto (`PreviewSpec(media, edit)`, sin desenfoque del inicio) para que las capturas y otras construcciones directas no cambien; el modelo siempre lo calcula.
