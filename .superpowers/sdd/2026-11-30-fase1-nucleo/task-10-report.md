# Tarea 10 — Renderizador OpenGL compartido: informe

Estado: **DONE_WITH_CONCERNS** (las preocupaciones son decisiones que conviene conocer, no fallos). Commit **1b36ad2** en `fase1-nucleo` (7 archivos nuevos, +896). Sin push.

## Qué se implementó
- `render/RenderFrame.kt`: `data class RenderFrame(bitmap, src: SrcRect, steps: List<FloatArray>, dim: Float)`, tal cual el brief.
- `render/gl/EglCore.kt`: las 5 firmas del brief (`makeCurrent`, `createWindowSurface(Any)`, `createOffscreen(w,h)`, `swap`, `release`) más 2 que hacen falta para el motor: `releaseSurface(s)` (si es la actual, antes deja el hilo sin contexto, para soltar la ventana en `onSurfaceDestroyed`) y `makeNothingCurrent()`. Configuración RGBA8888 + ES2 con ventana y pbuffer (si no hay, solo ventana); contexto ES 2.0. `release()` hace `eglTerminate`, que en Android va por cuenta de referencias, así que no afecta a otros contextos del proceso. `swap` devuelve Unit como el brief y, si falla, lo anota en logcat (`PaperCliff`) sin lanzar, para que una ventana perdida no tumbe el proceso (que es el de la app).
- `render/gl/GlSurfaces.kt`: `sealed class GlSurface` con `WindowSurface(egl, holder|surface|surfaceTexture)` (`makeCurrent`, `swap`, `release`) y `OffscreenSurface(egl, w, h)`. `release` es idempotente y no libera la ventana, que es del sistema o de la vista.
- `render/gl/Shaders.kt`: GLSL ES 1.00 y `packSteps`.
- `render/gl/WallpaperRenderer.kt`: `object TransitionSpec { FADE_MS = 1100L; ZOOM_MS = 1100L; ZOOM_FROM = 1.08f }` literal y `class WallpaperRenderer { show(to, transition, animate, startNanos); draw(w, h, nowNanos): Boolean; release() }`.

### Shader (una pasada, dos capas: «from» y «to»)
- Vértice: cuadro a pantalla completa; cada capa recibe su recorte como `vec4` (origen u,v y tamaño du,dv), con (0,0) arriba a la izquierda, como `SrcRect` y la fila 0 del bitmap.
- Fragmento (`highp` si `GL_FRAGMENT_PRECISION_HIGH`, si no `mediump`): por capa, `for i in 0..3: c = clamp((M[i] * vec4(c,1)).rgb, 0, 1)` → `c *= 1 − dim` → `gl_FragColor = vec4(mix(from, to, uMix), 1.0)`. Orden exacto del brief: matrices con recorte tras cada una, atenuado, mezcla. Salida siempre opaca.
- `packSteps`: cada matriz 4×5 por filas pasa a `mat4` por columnas (columna 3 = desplazamientos); los pasos que faltan son la identidad, que con el color ya recortado no cambia nada. `require` ≤ 4 pasos de 20 valores.

### Transiciones y estado
- Fundido: mezcla lineal en el tiempo (la prueba exige 0,5 a los 550 ms). Zoom suave: misma mezcla lineal y la entrante escala `1,08 + (1 − 1,08)·(1 − (1−p)³)` (ease-out cúbica) alrededor del centro de su recorte (se calcula en CPU como recorte reducido; nunca muestrea fuera del recorte). Corte o `animate = false`: inmediato. La primera foto (no había nada) también es inmediata.
- `draw` devuelve true mientras `now < start + duración`; al llegar al final borra la textura anterior y devuelve false. Antes de `start` dibuja la anterior (avance 0).
- **`show` a mitad de transición:** pinta la mezcla actual (en `startNanos`) en una textura del tamaño del último `draw` mediante un FBO, y esa captura pasa a ser la «from» (leída volteada, porque el FBO tiene la fila 0 abajo). Con avance 0 usa la anterior y con avance 1 la actual, sin FBO. Si el FBO no queda completo, usa la actual y lo anota en logcat.
- Texturas: se reutilizan si el bitmap es la misma instancia con el mismo `generationId` (por `WeakReference`, no retiene bitmaps), así que la vista previa puede llamar a `show` en cada gesto sin volver a subir nada. `GLUtils.texImage2D`; las que no son ARGB_8888 (HARDWARE, RGBA_F16, 565) se copian antes a ARGB_8888; si el lado largo supera `GL_MAX_TEXTURE_SIZE` (panorámicas) se reduce (el recorte es de 0 a 1, no cambia). LINEAR + CLAMP_TO_EDGE, sin mipmaps.
- Comprobaciones: `show`/`draw` lanzan `IllegalStateException` sin contexto EGL actual o con un contexto distinto del que creó el renderizador (uno por contexto). `release()` borra texturas y programa si su contexto está actual; si no, se van con `EglCore.release()`. `dim` se recorta a [0,1].
- Sin código de desenfoque.

## Pruebas y TDD (emulador `latidos`, Android 16, `-gpu swiftshader_indirect`, `ANDROID_SERIAL=emulator-5554`; el POCO no estuvo conectado y no se tocó)
Comando instrumentado: `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.render.gl.WallpaperRendererTest`

- **RED (instrumentada):** `> Task :app:compileDebugAndroidTestKotlin FAILED` — `e: …WallpaperRendererTest.kt:8:34 Unresolved reference 'RenderFrame'.`, `…26:31 Unresolved reference 'EglCore'.`, `…27:35 Unresolved reference 'OffscreenSurface'.`, `…28:36 Unresolved reference 'WallpaperRenderer'.` … `BUILD FAILED in 5s` (no compila, como dice el brief).
- **RED (JVM):** `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.render.gl.RendererMathTest"` → `Unresolved reference 'packSteps'`, `'transitionScale'`, `'transitionMix'`, `'zoomedRect'`, `'MAX_STEPS'` → `BUILD FAILED`.
- **GREEN:** primera ejecución `Starting 8 tests on latidos(AVD) - 16 / Finished 8 tests / BUILD SUCCESSFUL in 23s`; tras añadir `allFilters` 9/9; ejecución final sobre el código del commit: `testsuite … tests="9" failures="0" errors="0"`, `BUILD SUCCESSFUL in 18s`. JVM: `RendererMathTest` 2/2.
- **Suite JVM completa** `./gradlew :app:testDebugUnitTest`: `BUILD SUCCESSFUL`, **68 pruebas, 0 fallos** (66 + 2 nuevas; la tarea se ejecutó, no salió de caché).
- Las 5 pruebas del brief, literales: `mono_matchesCpuReference`, `dim30`, `fadeHalfway_mixes`, `cut_isImmediate`, `srcRect_cropsLeftHalf`. Los helpers (`renderSolid`, `renderFade`, `renderTransition`, `renderSplit`, `assertRgbNear`) están en la prueba; `assertRgbNear` comprueba **los 16 píxeles** de la superficie de 4×4, no uno. `renderSplit` usa un bitmap de 64 px para que el bilineal no mezcle el borde. Tiempos explícitos con `startNanos`/`nowNanos`, sin esperas. Ninguna tolerancia se tocó.
- **Pruebas añadidas** (cubren requisitos del brief que las 5 no tocan):
  - `allFilters_matchCpuReference`: los 6 filtros × 16 colores (un texel por píxel) contra `applySteps` (±2). Hacía falta: con rojo y Mono el recorte de cada paso nunca actúa, así que la prueba del brief no comprueba el recorte por paso.
  - `draw_isTrueOnlyWhileTransitioning`: true hasta 1099 ms y false a 1100 ms en Fundido y Zoom suave; Corte, `animate=false` y la primera foto son inmediatos.
  - `showMidTransition_startsFromWhatIsOnScreen`: rojo→azul a medias (0,5/0/0,5) y `show(verde)` en ese instante: el primer fotograma sigue siendo la mezcla, a mitad da (0,25/0,5/0,25) y al final verde.
  - `topOfImage_staysOnTop`: lo de arriba de la foto queda arriba, también en la captura de una transición a medias.
  - JVM `RendererMathTest`: `packSteps` aplicado como el shader = `applySteps` (6 filtros × 7 colores, 1e-6); Zoom suave 1,08 → 1 con ease-out (< 1,02 a mitad de tiempo), mezcla lineal y recorte ampliado desde el centro.
- **Mutaciones** (cada una aplicada y revertida a mano con Edit; logs `t10-mut1..5.log`), todas detectadas:
  1. Sin captura a mitad de transición → fallan `showMidTransition` y `topOfImage`.
  2. Captura sin voltear → falla `topOfImage`.
  3. Recorte solo al final, no tras cada paso → falla `allFilters` (`PAPEL #FFFFFF: se esperaba 249,9 … #0=[255, 255, 255]`).
  4. Pasos en orden inverso → fallan `allFilters` y `mono`.
  5. Fin de transición con `>` en vez de `>=` → fallan `draw_isTrue…` y `showMidTransition`.

Logs: `.superpowers/sdd/2026-11-30-fase1-nucleo/t10-red.log`, `t10-red-jvm.log`, `t10-green-jvm.log`, `t10-green.log`, `t10-all.log`, `t10-mut1..5.log`. Emulador apagado con `adb -s emulator-5554 emu kill` (`adb devices` vacío al final).

## Autorrevisión
- Firmas del brief literales; `TransitionSpec` con los valores del brief y de las restricciones globales (1,1 s; 1,08 → 1,0; atenuado como `rgb *= 1−dim`).
- Corregido en la revisión: (a) en `show` la textura se sube **antes** de la captura, así que si la subida falla no queda una captura huérfana ni un estado a medias; (b) `EglCore.release()` suelta el estado EGL del hilo también cuando el contexto ya no estaba actual, pero nunca si el hilo usa otro contexto; (c) un comentario de la prueba decía mal que con rojo y Mono el orden no importa.
- UTF-8 comprobado con `iconv` en los 7 archivos y en el mensaje del commit; sin avisos del compilador en estos archivos; sin restos de las mutaciones (`grep MUTACION` vacío).

## Preocupaciones y notas para las Tareas 12 y 17
1. **Desviaciones conscientes del brief:** 9 pruebas instrumentadas en vez de 5 (las 5 literales + 4) y 2 JVM nuevas; API extra en `EglCore` (`releaseSurface`, `makeNothingCurrent`) y las clases de `GlSurfaces.kt`.
2. **Curva del Fundido:** lineal, porque lo exige `fadeHalfway_mixes`. El prototipo usa CSS `ease`, que a mitad de tiempo ya va por ~0,80; si se quiere ese «arranque rápido» habría que cambiar la prueba del plan. En Zoom suave la mezcla también es lineal y solo la escala lleva ease-out.
3. **Captura a mitad de transición:** tiene el tamaño del último `draw`. Si la superficie cambia de tamaño entre ese `show` y el siguiente `draw` (girar a mitad de un fundido), esa transición sale estirada. Durante ese `show` llegan a convivir 4 texturas (anterior, actual, captura y nueva).
4. **Para el motor (T12):** después de `draw`, `swap`, y pedir otro fotograma (Choreographer) mientras `draw` devuelva true. En `onSurfaceDestroyed`, `WindowSurface.release()` antes de volver; las texturas siguen en el contexto y basta con una `WindowSurface` nueva + `makeCurrent`. `renderer.release()` necesita el contexto actual; si ya no hay superficie, `egl.release()` lo libera todo. Sin foto (`NO_ITEMS`), `draw` deja la pantalla negra: para el fondo liso `bg` se puede mostrar un bitmap de 1×1 de ese color.
5. **Color:** el renderizador no gestiona espacios de color. Conviene decodificar en sRGB (`ImageDecoder.setTargetColorSpace(SRGB)`); con fotos Display P3 los colores se verían algo apagados, aunque igual en el motor y en la vista previa.
6. Sin mipmaps: va bien dentro del contrato de `BitmapLoader` (como mucho 2× la pantalla); un bitmap mucho mayor que la vista se vería con algo de aliasing.

## Ronda de arreglos 1 — Fundido con la `ease` de CSS (commit 57992f9)
Decisión del controlador: manda el diseño («Fundido (1,1 s, como el prototipo)», es decir `transition: opacity 1.1s ease`), y el 0,5 que esperaba `fadeHalfway_mixes` en el plan era un defecto. Con esto queda resuelta la preocupación 2.
- **Cambio:** `transitionMix` de Fundido **y de Zoom suave** = `cssEase(p)`, que es `cubic-bezier(0.25, 0.1, 0.25, 1)` resuelta para x = transcurrido / 1100 ms (Newton y, de reserva, bisección, en Double) y que da y como mezcla. A mitad de tiempo vale 0,8024. Corte no cambia. La escala de Zoom suave sigue con ease-out cúbica, de 1,08 a 1, como dice el brief; no es el `ease-out` de CSS, pero el prototipo no tiene zoom con el que comparar. Helpers: `internal fun cubicBezier(x1, y1, x2, y2, x)` y `internal fun cssEase(t)` en `WallpaperRenderer.kt`.
- **Pruebas:**
  - `fadeHalfway_mixes` espera (0,1976; 0; 0,8024) ±3. `showMidTransition_startsFromWhatIsOnScreen` y `topOfImage_staysOnTop` usan los valores de `ease`.
  - Los valores de referencia se calcularon aparte por bisección en Python, así que las pruebas no dependen del helper: 0,408511, 0,802403 y 0,960459 en t = 0,25, 0,5 y 0,75.
  - JVM nuevas: `cssEase_matchesCssCubicBezier` (0 → 0, 1 → 1, los tres valores y la recta con (0, 0, 1, 1)) y `fadeAndSoftZoom_mixWithCssEase`.
  - `fadeHalfway_mixes` ya no es literal del plan, por decisión del controlador, y lo dice un comentario en la prueba.
- **RED JVM:** `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.render.gl.RendererMathTest"` → `e: …RendererMathTest.kt:26:26 Unresolved reference 'cssEase'.` … `…32:59 Unresolved reference 'cubicBezier'.` → `BUILD FAILED in 3s`.
- **RED instrumentada**, con las pruebas nuevas contra el código lineal en el emulador: `tests="9" failures="3"`, que son `fadeHalfway_mixes`, `showMidTransition_startsFromWhatIsOnScreen` y `topOfImage_staysOnTop`. Ejemplo: `se esperaba [50.388, 0.0, 204.612] ±3 en los 16 píxeles; distintos: #0=[127, 0, 127], …`.
- **GREEN:**
  - JVM: `RendererMathTest`, 4/4.
  - Instrumentada: `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.render.gl.WallpaperRendererTest` → `Starting 9 tests on latidos(AVD) - 16 / Finished 9 tests / BUILD SUCCESSFUL in 20s`, `tests="9" failures="0" errors="0"`.
- **Suite JVM completa:** `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL in 23s`, **70 pruebas, 0 fallos** (68 + 2).
- **Emulador:** se arrancó de nuevo solo para esto, con `ANDROID_SERIAL=emulator-5554`, y se apagó con `adb -s emulator-5554 emu kill`; `adb devices` quedó vacío. El POCO no estuvo conectado.
- **Logs:** `t10-fix-red-jvm.log`, `t10-fix-red.log`, `t10-fix-green-jvm.log`, `t10-fix-green.log` y `t10-fix-all.log`. UTF-8 comprobado con `iconv`.

## Ronda de corrección 1 — fallo de GL al subir la textura (commit d83b437)
Hallazgo Important 1 de la revisión, que era correcto:
- Con un error de GL en `GLUtils.texImage2D` (por ejemplo, `GL_OUT_OF_MEMORY`), `upload` solo lo anotaba en logcat.
- Después `show` borraba la textura anterior y dejaba una textura sin datos, que GLES 2.0 lee como negro: el fondo se fundía a negro.
- Esa textura quedaba asociada al bitmap, así que un `show` posterior con el mismo bitmap la reutilizaba y el fondo seguía negro.
- El comentario «si la subida falla, no ha cambiado nada» y el punto (a) de la autorrevisión solo eran ciertos cuando saltaba una excepción.
- Además, no se vaciaba `glGetError` antes de subir, así que se le podía atribuir a la subida un error de otra llamada.

**Qué cambió** (solo `WallpaperRenderer.kt`; las firmas públicas no cambian):
- `upload` vacía antes los errores de GL pendientes con `drainGlErrors`: como mucho 8 lecturas, y anota cada error en logcat.
- Si después de la subida hay error, `upload` borra la textura a medias y lanza `android.opengl.GLException` con el código en el mensaje.
- Las copias temporales (la conversión a ARGB_8888 o la reducción) se reciclan en un `finally`.
- `show` ya subía la textura antes de tocar el estado. Con la excepción no cambia nada: siguen la imagen actual, la transición en marcha y las texturas viejas, y no queda nada asociado al bitmap. Un `show` posterior con el mismo bitmap vuelve a intentar la subida.
- El KDoc de `show` documenta `@throws GLException`, para que la Tarea 12 la capture, la anote y conserve el fondo actual.
- Costura para pruebas: `@VisibleForTesting internal var texImage2DForTest: ((Bitmap) -> Unit)?`. Si no es null, sustituye a `GLUtils.texImage2D`. En producción es null, con el mismo patrón que `onGapForTest`.
- La captura de una transición a medias ya estaba cubierta. Si su textura no se crea, el framebuffer queda incompleto y se parte de la imagen actual: hay un salto, pero no negro. El error que deje pendiente lo vacía la siguiente subida.

**Pruebas nuevas** (instrumentadas, en `WallpaperRendererTest`):
- `uploadFailure_keepsWhatIsOnScreen_andRetries`:
  1. Deja un fundido de rojo a azul a medias.
  2. La costura hace una subida que falla de verdad: `glTexImage2D` con tamaño −1 da `GL_INVALID_VALUE` y deja la textura sin datos, igual que sin memoria.
  3. `show(verde)` lanza `GLException`.
  4. El fundido sigue igual, ≈ (0,1976; 0; 0,8024) en ese instante, y termina en azul.
  5. Sin la costura, `show` con el **mismo** bitmap verde lo sube de nuevo y se ve verde. Si la textura rota hubiera quedado en caché, se vería negro.
- `pendingGlError_isNotBlamedOnUpload`: `glEnable(0)` deja pendiente `GL_INVALID_ENUM`; después `show(rojo)` no lanza y se ve rojo.

**Comandos y salida:**
- Comando instrumentado, siempre con `ANDROID_SERIAL=emulator-5554`: `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.render.gl.WallpaperRendererTest`
- **RED**, con la costura ya añadida pero sin cambiar el comportamiento: `Starting 11 tests on latidos(AVD) - 16 / Finished 11 tests on latidos(AVD) - 16` → `BUILD FAILED in 22s`, `tests="11" failures="1"`.
  - Falla `uploadFailure_keepsWhatIsOnScreen_andRetries` con `java.lang.AssertionError: expected android.opengl.GLException to be thrown, but nothing was thrown`.
  - `pendingGlError_isNotBlamedOnUpload` pasaba, porque el código anterior nunca lanzaba. Que puede fallar lo demuestra la mutación A.
- **GREEN**, en la ejecución final sobre el código del commit: `Starting 11 tests … Finished 11 tests` → `BUILD SUCCESSFUL in 18s`, `tests="11" failures="0" errors="0"`.
- **Suite JVM:** `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL in 30s`, 70 pruebas, 0 fallos.
- **Mutaciones**, aplicadas y revertidas (`grep MUTACION` sale vacío):
  - A, sin `drainGlErrors()`: falla `pendingGlError_isNotBlamedOnUpload` con `android.opengl.GLException: No se pudo subir la textura de 8×8: 0x500`.
  - C, borrar las texturas viejas antes de subir (el orden contrario): falla `uploadFailure_keepsWhatIsOnScreen_andRetries` con `se esperaba [50.388, 0.0, 204.612] ±3 en los 16 píxeles; distintos: #0=[0, 0, 0], …`, que es el fundido a negro del hallazgo.
- **Emulador:** se arrancó solo para esto y se apagó con `adb -s emulator-5554 emu kill`; `adb devices` quedó vacío. El POCO no estuvo conectado.
- **Logs:** `t10-c1-red.log`, `t10-c1-green.log`, `t10-c1-mutA.log`, `t10-c1-mutC.log` y `t10-c1-all.log`.
- **Nota para la Tarea 12:** `GLException.getError()` no es público en Android, así que el código solo va en el mensaje. Basta con capturar `GLException` alrededor de `show`.
