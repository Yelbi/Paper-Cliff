# Fase 1 — Núcleo con tus fotos: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** que la APK instalable de Paper Cliff rote fotos del teléfono como fondo animado en bloqueo e inicio, con bienvenida, Inicio, Crear carrusel, Vista previa y Aplicar, importar desde otras apps, Ajustes, widget, mosaico y avisos.

**Architecture:**
- Una sola app `:app` en Kotlin + Jetpack Compose, con paquetes por responsabilidad.
- El motor es un `WallpaperService` que corre en el mismo proceso que la app. Las decisiones de cuándo cambiar están en un controlador puro (`EngineController`) que se prueba sin Android.
- Un renderizador OpenGL ES 2 único dibuja el fondo real y la vista previa.
- Room guarda carruseles, ediciones, asignaciones y estado de rotación; DataStore guarda los ajustes.

**Tech Stack:** AGP 9.3.1 (Kotlin integrado), Gradle 9.7.1, Kotlin 2.4.10, KSP 2.3.14, Compose BOM 2026.11.01, Room 2.8.5, DataStore 1.3.0, Coil 3.6.3, WorkManager 2.12.0; JUnit 4.13.2, Robolectric 4.18.1, Roborazzi 1.80.0, Playwright (Node) para las capturas del prototipo.

**Spec:** `docs/superpowers/specs/2026-11-27-paper-cliff-design.md`. Fase 1 de la §9, más las §3, §5, §6.1–§6.6, §6.9–§6.12, §7 y §8. Prototipo: `design/Paper Cliff.dc.html` (`renderVals()`).

## Global Constraints

- **SDK:** minSdk 29, targetSdk 36 y **compileSdk 37**. Las versiones de AndroidX del catálogo lo exigen (Fase 0, hallazgo 5). En esta laptop ya están instaladas `platforms;android-37.0` y `android-37.1`; en otra máquina se instalan con `sdkmanager`. Si alguna dependencia pide la 37.1, se fija la versión menor con la DSL de AGP 9 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`). namespace y applicationId provisional `com.papercliff.app`; versionCode 1, versionName "1.0".
- **Versiones exactas** en `gradle/libs.versions.toml`:

  | Paquete | Versión | Paquete | Versión |
  |---|---|---|---|
  | agp | 9.3.1 | room | 2.8.5 |
  | kotlin | 2.4.10 | datastore | 1.3.0 |
  | ksp | 2.3.14 | coil | 3.6.3 |
  | composeBom | 2026.11.01 | work | 2.12.0 |
  | activityCompose | 1.13.0 | junit | 4.13.2 |
  | lifecycle | 2.11.1 | robolectric | 4.18.1 |
  | coreKtx | 1.19.1 | roborazzi | 1.80.0 |
  | coroutines | 1.11.0 | androidxTestExtJunit | 1.3.0 |
  | uiautomator | 2.4.1 | | |

  Con AGP 9 **no** se aplica `org.jetbrains.kotlin.android` en `:app`, porque Kotlin ya viene integrado. En el `build.gradle.kts` raíz se declara `alias(libs.plugins.kotlin.android) apply false` para fijar Kotlin 2.4.10, como en `MikuAvatar`.
- **Textos:** interfaz en español. Todos los textos van en `app/src/main/res/values/strings.xml`, copiados literalmente del prototipo salvo los cambios de la §5 del diseño y los textos nuevos que da este plan.
- **Medidas:** 1 px CSS del prototipo = 1 dp. Los tamaños de letra pasan de px a sp. `letter-spacing` en em → `TextUnit` em. `line-height: 1` → `lineHeight = 1.em` con `LineHeightStyle(Center, Trim.Both)`.
- **Fuentes incluidas:**
  - Space Grotesk (OFL), pesos 300–700.
  - JetBrains Mono (OFL), 400 y 500.
  - Material Symbols Rounded (Apache 2.0) con opsz 24, wght 300 y GRAD 0, y FILL 0 o 1.
- **Galería completa:** acceso completo a la galería, como en el prototipo. `<uses-feature android:name="android.software.live_wallpaper" android:required="true"/>` y comprobación al abrir la app.
- **Permisos prohibidos:** nada de `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `ACCESS_BACKGROUND_LOCATION` ni servicio en primer plano permanente. Sin IA, sin Pexels, Unsplash ni Pixabay, y sin «Profundidad».
- **Filtros** (CSS exacto):

  | Nombre | CSS |
  |---|---|
  | Original | `none` |
  | Papel | `sepia(.22) saturate(.85) brightness(1.04) contrast(.96)` |
  | Mono | `grayscale(1) contrast(1.08)` |
  | Frío | `saturate(.9) hue-rotate(-12deg) brightness(1.03)` |
  | Cálido | `sepia(.3) saturate(1.25) hue-rotate(-8deg)` |
  | Noche | `brightness(.68) contrast(1.12) saturate(.75)` |
- **Ritmo y disparadores:**
  - Intervalos: 1, 5, 10, 15, 30, 60, 360 y 1440 min.
  - «Al desbloquear» solo cambia si pasó al menos 1 minuto desde el último cambio.
  - Transiciones: Fundido (1,1 s), Corte y Zoom suave (1,1 s; la entrante pasa de escala 1,08 a 1,0 mientras aparece).
- **Edición:** encuadre de 100 a 200 %; desenfoque de 0 a 24 px, con escala ×1,06 cuando hay desenfoque; atenuado de 0 a 60 %. El desenfoque en píxeles del dispositivo es `px × anchoSuperficie / 412`.
- **Batería baja:** umbrales de 10, 15, 20 o 30 %, con 20 % por defecto.
- **Carrusel nuevo por defecto:** cada 10 min, Aleatorio, Fundido, «Al desbloquear» y «Doble toque» activados, «Al conectar el cargador» desactivado, «Esperar a que se apague la pantalla» activado, destino «Uno distinto en cada una» (si el inicio aún no tiene carrusel, «Bloqueo e inicio»: Ruling 4 de la revisión final).
- **Fuera de la Fase 1 (no aparecen):** videos, Explorar y «Galería», Horario, reglas, «Hoy» y ubicación. Las pestañas Explorar y Horario muestran «Explorar llega en una próxima versión.» y «Horario llega en una próxima versión.».
- **Git:** rama `fase1-nucleo`, un commit local por tarea con la identidad del repositorio. Push y merge solo con el visto bueno del usuario.
- **Comandos:** desde la raíz del repositorio, `./gradlew` en Git Bash (en PowerShell, `.\gradlew.bat`). Las pruebas instrumentadas necesitan el emulador con Android 16 encendido.
- **Resultados de la Fase 0, ya incorporados a este plan** (`docs/superpowers/fase0-resultados.md`, 30/11/2026):
  - El plan B con `setBitmap(…, FLAG_LOCK)` al recibir `SCREEN_OFF` funciona en el emulador y en el POCO. En HyperOS **es el único camino para el bloqueo**, porque aplica los fondos animados de terceros solo al inicio.
  - El doble toque llega por `onTouchEvent` y por `onCommand("android.wallpaper.tap")`.
  - `notifyColorsChanged()` con la pantalla apagada no da problemas.
  - **Cambio respecto al diseño original del plan:** «visible con el bloqueo activo» **no** sirve para saber si el motor está en el bloqueo (en HyperOS ocurre durante la animación de desbloqueo). Se usa `LockPlacement` (Tarea 11), que se basa en `getWallpaperFlags()` (API 34+) o en `WallpaperManager.getWallpaperId(FLAG_LOCK)`.
  - **Cambio:** el receptor de sucesos se registra con `RECEIVER_EXPORTED` (Tarea 12); con `NOT_EXPORTED` no llega `USER_PRESENT`.
  - Los coeficientes `k` y `p` ya están en la §8 de los resultados, medidos con el día de uso del 30/11. La Tarea 18 los copia de ahí.

## Review Focus

1. **Una foto se borra o se mueve después de añadirla.** El motor salta a la siguiente, la quita del carrusel y no deja pantalla negra ni entra en un bucle. Lo prueban `CarouselRepositoryTest.dropMissing_removesItem_keepsCurrentValid` (Tarea 8) y `FrameSourceTest.loadFailure_dropsAndShowsNext` (Tarea 12).
2. **Un carrusel tiene 0 o 1 fotos** (álbum vacío o permiso retirado). No hay cambios automáticos ni bucles, e Inicio explica el motivo. Lo prueban `RotationTest.next_singleItem_staysSame`, `RotationTest.current_empty_isNull` (Tarea 5), `EngineControllerTest.singleItem_noTick_noAdvance` (Tarea 11) y `HomeViewModelTest.noItems_showsReason` (Tarea 15).
3. **Imágenes extremas** (panorámicas, de 50 MP o de 100×100) **y superficies apaisadas** (tabletas y plegables). El recorte es correcto y no hay falta de memoria. Lo prueban `EditTransformTest.panorama_inTallView`, `EditTransformTest.landscapeSurface` (Tarea 7) y `BitmapLoaderTest.huge_isDecodedAtTargetSize` (Tarea 12).
4. **El reloj va hacia atrás o el proceso se reinicia.** El estado se recupera de Room y la cuenta atrás nunca sale negativa ni enorme. Lo prueban `EngineControllerTest.clockBackwards_resetsLastChange` (Tarea 11) y `CarouselRepositoryTest.rotation_survivesReopen` (Tarea 8).
5. **Otro fondo sustituye a Paper Cliff o el selector se cancela.** Inicio lo avisa con «Activar» y hay una notificación. Lo prueban `HomeViewModelTest.notActive_showsBanner` (Tarea 15) y `WallpaperCheckWorkerTest.notActive_postsNotification` (Tarea 19).

---

### Task 1: Esqueleto del proyecto

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/mipmap-anydpi/ic_launcher.xml` (icono adaptable vectorial provisional)
- Create: `app/src/main/kotlin/com/papercliff/app/{PaperCliffApp.kt, MainActivity.kt, AppGraph.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/SmokeTest.kt`

**Interfaces:**
- Produces:
  - `class PaperCliffApp : Application { lateinit var graph: AppGraph }`.
  - `class AppGraph(val context: Context)` es el contenedor de dependencias a mano; las tareas siguientes le añaden propiedades `val … by lazy`.
  - `fun Context.graph(): AppGraph`.

- [ ] **Paso 1: escribir la prueba que falla.**

```kotlin
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun launches_showsAppName() { compose.onNodeWithText("Paper Cliff").assertExists() }
}
```

- [ ] **Paso 2: ejecutarla y ver que falla.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.SmokeTest"`
  - Expected: falla de compilación (no existe `MainActivity`). Antes hay que crear el proyecto:
    - El wrapper se genera con la distribución de Gradle 9.7.1 en caché: `~/.gradle/wrapper/dists/gradle-9.7.1-bin/*/gradle-9.7.1/bin/gradle wrapper --gradle-version 9.7.1`.
    - Los plugins de `:app` son `com.android.application`, `org.jetbrains.kotlin.plugin.compose`, `com.google.devtools.ksp`, `androidx.room` e `io.github.takahirom.roborazzi`.
    - Además: `buildFeatures.compose = true`, Java 17, `testOptions.unitTests.isIncludeAndroidResources = true` y `room { schemaDirectory("$projectDir/schemas") }`.
- [ ] **Paso 3: implementar `MainActivity` y `PaperCliffApp`.**
  - `MainActivity : ComponentActivity` llama a `enableEdgeToEdge()` y muestra `Text("Paper Cliff")`; las tareas siguientes la cambian.
  - El manifiesto declara el `uses-feature` de fondos animados de «Global Constraints» y el tema sin barra de título, con `windowBackground` `#F6F5F1` en claro y `#111215` en oscuro.
- [ ] **Paso 4: ejecutar la prueba y ver que pasa.**
  - Run: el comando del paso 2.
  - Expected: `BUILD SUCCESSFUL`, 1 prueba superada.
  - Además, `./gradlew :app:assembleDebug` termina con `BUILD SUCCESSFUL`.
- [ ] **Paso 5: commit.** `git add -A && git commit -m "Esqueleto de la app Paper Cliff"`

### Task 2: Colores, tipografías, tema e iconos

**Files:**
- Create: `app/src/main/res/font/space_grotesk.ttf` (la variable), `jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`, `material_symbols_rounded.ttf`
- Create: `app/src/main/assets/licencias/{space-grotesk-OFL.txt, jetbrains-mono-OFL.txt, material-symbols-APACHE-2.0.txt}`
- Create: `app/src/main/kotlin/com/papercliff/app/ui/theme/{PcColors.kt, PcType.kt, PcTheme.kt, PcIcon.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/ui/theme/PcThemeTest.kt`

**Interfaces:**
- Produces:
  - `data class PcColors(val ink: Color, val ink2: Color, val bg: Color, val surf: Color, val surf2: Color, val line: Color, val lineStrong: Color, val lineDashed: Color, val acc: Color, val accSoft: Color, val accInk: Color, val onAcc: Color, val off: Color, val barIdle: Color)`
  - `val LightPcColors`, `val DarkPcColors`.
  - `enum class ThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Oscuro") }`
  - `@Composable fun PaperCliffTheme(mode: ThemeMode, content: @Composable () -> Unit)`. Proporciona `LocalPcColors`; `object Pc { val colors: PcColors @Composable get() }`.
  - `val SpaceGrotesk: FontFamily`, `val JetBrainsMono: FontFamily`.
  - `@Composable fun PcIcon(name: String, size: TextUnit = 24.sp, filled: Boolean = false, color: Color = LocalContentColor.current, modifier: Modifier = Modifier)`
  - `@Composable fun MonoLabel(text: String, size: TextUnit = 11.sp, trackingEm: Float = 0.12f, color: Color = Pc.colors.ink2)`. Es la etiqueta en JetBrains Mono 500 y mayúsculas.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
@RunWith(AndroidJUnit4::class)
class PcThemeTest {
    @get:Rule val compose = createComposeRule()
    @Test fun colors_matchPrototype() {
        assertEquals(Color(0xFF17181C), LightPcColors.ink); assertEquals(Color(0xFFF1F0EC), DarkPcColors.ink)
        assertEquals(Color(0xFF3366E6), LightPcColors.acc); assertEquals(Color(0xFF5B8CFF), DarkPcColors.acc)
        assertEquals(Color(0xFFF6F5F1), LightPcColors.bg); assertEquals(Color(0xFF111215), DarkPcColors.bg)
        assertEquals(Color(23, 24, 28).copy(alpha = .12f), LightPcColors.line)
    }
    @Test fun icon_isOneGlyph_notText() {   // si la ligadura falla, "skip_next" ocupa ~9 letras de ancho
        compose.setContent { PcIcon("skip_next", size = 24.sp, modifier = Modifier.testTag("i")) }
        val w = compose.onNodeWithTag("i").getUnclippedBoundsInRoot().width
        assertTrue("ancho $w", w in 22.dp..26.dp)
    }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.theme.PcThemeTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar.**
  - **Colores (claro / oscuro), tomados del objeto `C` y de los estilos del prototipo:**

    | Token | Claro | Oscuro |
    |---|---|---|
    | ink | `#17181C` | `#F1F0EC` |
    | ink2 | `#5E6068` | `#A3A5AD` |
    | bg | `#F6F5F1` | `#111215` |
    | surf | `#FFFFFF` | `#1A1B1F` |
    | surf2 | `#ECEBE5` | `#25262B` |
    | line | rgba(23,24,28,.12) | rgba(241,240,236,.14) |
    | lineStrong | rgba(23,24,28,.16) | rgba(241,240,236,.18) |
    | lineDashed | rgba(23,24,28,.25) | rgba(241,240,236,.25) |
    | acc | `#3366E6` | `#5B8CFF` |
    | accSoft | `#E4EBFD` | `#1E2742` |
    | accInk | `#2449B8` | `#8FB0FF` |
    | onAcc | `#FFFFFF` | `#0A0F1F` |
    | off | `#D6D5CF` | `#3A3B41` |
    | barIdle | `#C9C8C2` | `#45464C` |
  - **Fuentes:**
    - Space Grotesk se usa con `FontVariation.weight(300…700)`.
    - Material Symbols se descarga recortada con `curl "https://fonts.googleapis.com/css2?family=Material+Symbols+Rounded:opsz,wght,FILL,GRAD@24,300,0..1,0&icon_names=<lista>&display=block"`. Con el User-Agent de curl, Google devuelve TTF.
    - `<lista>`, en orden alfabético y separada por comas: add, arrow_back, arrow_forward, autorenew, battery_charging_full, battery_full, blur_on, bolt, check, check_circle, chevron_right, close, crop, dark_mode, delete, eco, explore, flashlight_on, home, info, lock, lock_open, notifications, pause, phone_android, photo_camera, photo_filter, photo_library, play_arrow, playlist_add, schedule, search, settings, signal_cellular_alt, skip_next, touch_app, wifi.
    - `PcIcon` usa dos `FontFamily`, una con `FontVariation.Settings("FILL" 0)` y otra con `("FILL" 1)`.
  - **Tema:** `PaperCliffTheme` resuelve SYSTEM con `isSystemInDarkTheme()`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 2 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -am "Tema: colores, tipografías e iconos del prototipo"` (añadiendo antes los archivos nuevos)

### Task 3: Prototipo de referencia de la Fase 1, capturas y comparador

**Files:**
- Create: `design/fase1-referencia.dc.html` (copia de `design/Paper Cliff.dc.html` con los cambios del paso 1)
- Create: `tools/referencia/package.json` (dependencia `playwright`), `tools/referencia/capturas.mjs`
- Create: `design/referencia/capturas/*.png` (generadas)
- Create: `app/src/test/kotlin/com/papercliff/app/testing/ReferenceCompare.kt`
- Test: `app/src/test/kotlin/com/papercliff/app/testing/ReferenceCompareTest.kt`

**Interfaces:**
- Produces:
  - `object ReferenceCompare { fun diffRatio(actual: BufferedImage, expected: BufferedImage, channelTolerance: Int = 32, radius: Int = 2, ignoreTopPx: Int = 72, ignoreBottomPx: Int = 24): Double; fun assertMatches(actual: File, expected: File, maxDiffRatio: Double = 0.04, diffOut: File) }`
  - Un píxel cuenta como distinto si **ningún** píxel a `radius` de distancia en la otra imagen está dentro de `channelTolerance` en los cuatro canales.
  - Capturas `design/referencia/capturas/<estado>-<claro|oscuro>.png` a 824×1784 (412×892 a escala 2).

- [ ] **Paso 1: crear `design/fase1-referencia.dc.html`** con estos cambios y ninguno más:
  - (a) **Permisos:** la fila «Segundo plano» pasa a título «Fondo animado», con el texto «Para cambiar el fondo a tiempo, aunque la app esté cerrada.» y el botón «Activar»; al concederse, «Listo». Se quita la fila opcional «Ubicación aproximada».
  - (b) **«¿Por dónde empezamos?»:** solo queda «Con mis fotos».
  - (c) **Inicio:** se quita la sección «Hoy». La tarjeta de batería dice «Hoy, **≈ 0,6 %** de batería · ahorro inteligente activo».
  - (d) **Crear, paso 1:** se oculta el selector «Mis fotos / Galería / Videos».
  - (e) **Crear, paso 3:** se quita la fila «Profundidad en el bloqueo».
  - (f) **Vista previa:** las herramientas son Encuadre, Filtros y Desenfoque (fuera la capa y el interruptor de profundidad). La herramienta por defecto es «Filtros».
  - (g) **Ajustes:**
    - Se quitan «Videos en pausa con Ahorro de batería», «Calidad de video» y «Descargar solo con Wi-Fi».
    - «0,6 %» pasa a «≈ 0,6 %».
    - Antes de «Apariencia», una sección «Pantalla de bloqueo» con un selector «Automática / Animada / Foto fija» (Automática marcada) y el texto «Paper Cliff elige según tu teléfono».
    - En Permisos: «Fotos y videos», «Fondo animado» (Activo) y «Notificaciones».
    - Antes del pie, una fila «Créditos y licencias» con `chevron_right`.
  - (h) `VIDEO = []`: sin insignias «VIVO» ni movimiento.
- [ ] **Paso 2: escribir `tools/referencia/capturas.mjs`** con Playwright:
  - Chromium a 1280×1000 con `deviceScaleFactor: 2` y `colorScheme` claro u oscuro.
  - `page.clock.install({ time: new Date('2026-11-27T09:41:00') })` y luego `pauseAt`, para que no se mueva nada.
  - Captura del elemento de 412×892 de la pantalla del teléfono.
  - Estados, navegando con clics como haría una persona:

    | Estado | Pantalla |
    |---|---|
    | `bienvenida` | |
    | `permisos` | ninguno concedido |
    | `primer-paso` | |
    | `inicio-bloqueo` | |
    | `inicio-inicio` | |
    | `crear-1` | |
    | `crear-2` | |
    | `crear-3` | |
    | `vista-previa-bloqueo` | id 1045, Filtros |
    | `vista-previa-inicio` | |
    | `aplicar` | |
    | `ajustes` | |
  - Run: `cd tools/referencia && npm install && npx playwright install chromium && node capturas.mjs`
  - Expected: 24 PNG en `design/referencia/capturas/`.
- [ ] **Paso 3: escribir las pruebas del comparador, que fallan.**

```kotlin
class ReferenceCompareTest {
    private fun img(w: Int, h: Int, fill: Int) = BufferedImage(w, h, TYPE_INT_ARGB).apply { for (x in 0 until w) for (y in 0 until h) setRGB(x, y, fill) }
    @Test fun identical_isZero() { assertEquals(0.0, ReferenceCompare.diffRatio(img(100, 200, -1), img(100, 200, -1), ignoreTopPx = 0, ignoreBottomPx = 0), 0.0) }
    @Test fun block_counts() {
        val a = img(100, 200, -1); val b = img(100, 200, -1); for (x in 40 until 50) for (y in 90 until 100) b.setRGB(x, y, 0xFF000000.toInt())
        assertEquals(100.0 / 20000, ReferenceCompare.diffRatio(a, b, ignoreTopPx = 0, ignoreBottomPx = 0), 1e-9)
    }
    @Test fun onePixelShift_isTolerated() { /* línea negra de 1 px en x=50 frente a x=51 */ assertEquals(0.0, /* … */ 0.0, 0.0) }
    @Test(expected = IllegalArgumentException::class) fun sizeMismatch_throws() { ReferenceCompare.diffRatio(img(10, 10, -1), img(10, 11, -1)) }
}
```

- [ ] **Paso 4: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.testing.ReferenceCompareTest"`
  - Expected: no compila.
- [ ] **Paso 5: implementar `ReferenceCompare`.**
  - `assertMatches` escribe la imagen de diferencias en `diffOut`: los píxeles distintos en magenta sobre la referencia aclarada.
  - Falla con `"<archivo>: <ratio> > <max>"`.
- [ ] **Paso 6: ejecutar y ver que pasan.**
  - Run: el comando del paso 4.
  - Expected: 4 pruebas superadas.
- [ ] **Paso 7: commit.** `git add design tools app/src/test && git commit -m "Referencias del prototipo para la Fase 1 y comparador de capturas"`

### Task 4: Modelo de dominio y formatos

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/domain/Model.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/core/{Formats.kt, Clock.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/core/FormatsTest.kt`

**Interfaces:**
- Produces (`domain`):
  - `enum class Screen { LOCK, HOME }`
  - `enum class Target(val label: String, val desc: String) { BOTH("Bloqueo e inicio","El mismo fondo en las dos"), LOCK_ONLY("Solo bloqueo","El inicio no cambia"), HOME_ONLY("Solo inicio","El bloqueo no cambia"), DISTINCT("Uno distinto en cada una","El inicio sigue con «%s»") }`
  - `enum class Order(val label: String) { IN_ORDER("En orden"), RANDOM("Aleatorio") }`
  - `enum class Transition(val label: String) { FADE("Fundido"), CUT("Corte"), SOFT_ZOOM("Zoom suave") }`
  - `data class Triggers(val unlock: Boolean = true, val doubleTap: Boolean = true, val charge: Boolean = false, val waitScreenOff: Boolean = true)`
  - `enum class TriggerKind { UNLOCK, DOUBLE_TAP, CHARGE, WAIT_SCREEN_OFF }`
  - `data class Rhythm(val intervalMin: Int = 10, val order: Order = Order.RANDOM, val transition: Transition = Transition.FADE, val triggers: Triggers = Triggers())`
  - `@JvmInline value class MediaKey(val value: String)`: `content://…`, `file://…` o, solo en pruebas, `demo:<id>`.
  - `sealed interface AlbumRef { data class Bucket(val id: Long, val name: String) : AlbumRef; data object Favorites : AlbumRef }`
  - `data class Carousel(val id: Long = 0, val name: String, val target: Target = Target.DISTINCT, val rhythm: Rhythm = Rhythm(), val blurOnHome: Boolean = false, val album: AlbumRef? = null, val items: List<MediaKey> = emptyList())`
  - `enum class FilterName(val label: String) { ORIGINAL("Original"), PAPEL("Papel"), MONO("Mono"), FRIO("Frío"), CALIDO("Cálido"), NOCHE("Noche") }`
  - `data class Edit(val filter: FilterName = FilterName.ORIGINAL, val blurPx: Int = 0, val dimPct: Int = 0, val zoomPct: Int = 100, val panX: Float = 50f, val panY: Float = 50f)`
  - `data class RotationState(val carouselId: Long, val cycle: Int, val index: Int, val lastChangeAt: Long, val temp: MediaKey?, val bag: List<MediaKey>)`
  - `sealed interface ScreenAssignment { data class CarouselRef(val carouselId: Long) : ScreenAssignment; data class Fixed(val media: MediaKey) : ScreenAssignment; data object None : ScreenAssignment }`
- Produces (`core`):
  - `fun interface Clock { fun now(): Long }`, `object SystemClockSource : Clock`.
  - `fun intervalLabel(min: Int): String`, `fun intervalBig(min: Int): Pair<String, String>`, `fun countdownLabel(seconds: Double): String`
  - `fun decimalEs(x: Double, digits: Int = 1): String`, `fun percentEs(x: Double): String`, `fun thousandsEs(n: Int): String`, `fun fondos(n: Int): String`
  - `fun rhythmLine(min: Int, order: Order): String`, `fun carouselMeta(count: Int, min: Int, order: Order): String`, `fun positionLabel(index: Int, total: Int): String`
  - `fun lockDateShort(d: LocalDate): String`, `fun lockDateLong(d: LocalDate): String`, `fun clockLabel(t: LocalTime): String`
  - Los nombres de días y meses en español van en arrays propios. No se usan formateadores de `Locale`, porque la JVM y el ICU de Android dan resultados distintos.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class FormatsTest {
    @Test fun interval() { assertEquals(listOf("1 min","5 min","10 min","15 min","30 min","1 h","6 h","1 día"), listOf(1,5,10,15,30,60,360,1440).map(::intervalLabel)) }
    @Test fun intervalBig() { assertEquals("1" to "minuto", intervalBig(1)); assertEquals("10" to "minutos", intervalBig(10)); assertEquals("1" to "hora", intervalBig(60)); assertEquals("6" to "horas", intervalBig(360)); assertEquals("1" to "día", intervalBig(1440)) }
    @Test fun countdown() { assertEquals("07:42", countdownLabel(462.0)); assertEquals("07:42", countdownLabel(461.2)); assertEquals("00:00", countdownLabel(-3.0)); assertEquals("1:00:00", countdownLabel(3600.0)) }
    @Test fun numbers() { assertEquals("0,6", decimalEs(0.6)); assertEquals("2", decimalEs(2.0, 0)); assertEquals("0,6 %", percentEs(0.6)); assertEquals("1.204", thousandsEs(1204)); assertEquals("18", thousandsEs(18)) }
    @Test fun counts() { assertEquals("1 fondo", fondos(1)); assertEquals("12 fondos", fondos(12)) }
    @Test fun lines() {
        assertEquals("Cada 10 min · aleatorio", rhythmLine(10, Order.RANDOM))
        assertEquals("12 fondos · cada 10 min · aleatorio", carouselMeta(12, 10, Order.RANDOM))
        assertEquals("6 fondos · cada 1 h · en orden", carouselMeta(6, 60, Order.IN_ORDER))
        assertEquals("04 / 12", positionLabel(3, 12))
    }
    @Test fun dates() {
        val d = LocalDate.of(2026, 11, 27)
        assertEquals("jueves, 27 nov", lockDateShort(d)); assertEquals("jueves, 27 de noviembre", lockDateLong(d)); assertEquals("9:41", clockLabel(LocalTime.of(9, 41)))
    }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.core.FormatsTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar `Model.kt`, `Formats.kt` y `Clock.kt`** con las firmas de arriba. `countdownLabel` redondea hacia arriba y nunca baja de 0, como `mmss` del prototipo.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 7 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Modelo de dominio y formatos del prototipo"` (con `git add` de los archivos nuevos)

### Task 5: Rotación de los carruseles

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/domain/Rotation.kt`
- Test: `app/src/test/kotlin/com/papercliff/app/domain/RotationTest.kt`

**Interfaces:**
- Consumes: `RotationState`, `MediaKey` y `Order` (Tarea 4).
- Produces: `object Rotation` con:
  - `fun start(carouselId: Long, items: List<MediaKey>, order: Order, now: Long): RotationState`
  - `fun current(s: RotationState): MediaKey?`: devuelve `temp ?: bag.getOrNull(index)`.
  - `fun next(s: RotationState, items: List<MediaKey>, order: Order, now: Long): RotationState`
  - `fun reconcile(s: RotationState, items: List<MediaKey>, order: Order): RotationState`
  - `fun applyMedia(s: RotationState, media: MediaKey, keep: Boolean, now: Long): RotationState`
  - `fun upcoming(s: RotationState, items: List<MediaKey>, order: Order, count: Int): List<MediaKey>`
  - `fun bagFor(carouselId: Long, cycle: Int, items: List<MediaKey>, order: Order, avoidFirst: MediaKey?): List<MediaKey>`
- La mezcla es determinista: `items.shuffled(Random(carouselId * 1_000_003 + cycle))`. Si el primero es igual a `avoidFirst` y hay más de uno, se intercambian el primero y el segundo. Gracias a eso, `upcoming` puede calcular la vuelta siguiente.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class RotationTest {
    private val k = (1..5).map { MediaKey("m$it") }
    @Test fun inOrder_cycles() { var s = Rotation.start(1, k, Order.IN_ORDER, 0); repeat(5) { s = Rotation.next(s, k, Order.IN_ORDER, 1) }; assertEquals(k[0], Rotation.current(s)); assertEquals(1, s.cycle) }
    @Test fun random_visitsAllBeforeRepeating_andNoImmediateRepeat() {
        var s = Rotation.start(7, k, Order.RANDOM, 0); val seen = mutableListOf(Rotation.current(s)!!)
        repeat(4) { s = Rotation.next(s, k, Order.RANDOM, 1); seen += Rotation.current(s)!! }
        assertEquals(k.toSet(), seen.toSet()); val last = seen.last(); s = Rotation.next(s, k, Order.RANDOM, 2); assertNotEquals(last, Rotation.current(s))
    }
    @Test fun temp_showsThenContinuesAfterOriginal() {   // doApply sin «Añadir» del prototipo
        var s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 1); s = Rotation.applyMedia(s, MediaKey("x"), keep = false, now = 5)
        assertEquals(MediaKey("x"), Rotation.current(s)); s = Rotation.next(s, k, Order.IN_ORDER, 6); assertEquals(k[2], Rotation.current(s)); assertNull(s.temp)
    }
    @Test fun keep_insertsAfterCurrent() { var s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 1); s = Rotation.applyMedia(s, MediaKey("x"), keep = true, now = 5); assertEquals(listOf(k[0], k[1], MediaKey("x"), k[2], k[3], k[4]), s.bag); assertEquals(2, s.index) }
    @Test fun applyExisting_jumpsToIt() { var s = Rotation.start(1, k, Order.IN_ORDER, 0); s = Rotation.applyMedia(s, k[3], keep = true, now = 5); assertEquals(k[3], Rotation.current(s)); assertEquals(5, s.bag.size) }
    @Test fun reconcile_keepsCurrent_dropsMissing_appendsNew() { val s0 = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 2); val items = listOf(k[0], k[2], k[4], MediaKey("n")); val s = Rotation.reconcile(s0, items, Order.IN_ORDER); assertEquals(k[2], Rotation.current(s)); assertEquals(items, s.bag) }
    @Test fun upcoming_crossesIntoNextCycle() { val s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 4); assertEquals(listOf(k[0], k[1]), Rotation.upcoming(s, k, Order.IN_ORDER, 2)) }
    @Test fun next_singleItem_staysSame() { val one = listOf(k[0]); assertEquals(k[0], Rotation.current(Rotation.next(Rotation.start(1, one, Order.RANDOM, 0), one, Order.RANDOM, 1))) }
    @Test fun current_empty_isNull() { assertNull(Rotation.current(Rotation.start(1, emptyList(), Order.RANDOM, 0))) }
    @Test fun next_setsLastChangeAt() { assertEquals(99, Rotation.next(Rotation.start(1, k, Order.RANDOM, 0), k, Order.RANDOM, 99).lastChangeAt) }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.domain.RotationTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar `Rotation`** con las firmas de arriba. `next` empieza vuelta nueva al pasar del final, con `avoidFirst = bag.last()`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 10 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Rotación: orden, aleatorio sin repetir, temporales y reconciliación"`

### Task 6: Filtros con las matrices de CSS y la referencia de Chrome

**Files:**
- Create: `tools/referencia/filtros.mjs`, `app/src/test/resources/filtros-chrome.json`
- Create: `app/src/main/kotlin/com/papercliff/app/render/CssFilters.kt`
- Test: `app/src/test/kotlin/com/papercliff/app/render/CssFiltersTest.kt`

**Interfaces:**
- Consumes: `FilterName` (Tarea 4).
- Produces:
  - `sealed interface CssFn { fun matrix(): FloatArray }`: 20 valores, una matriz de 4×5 por filas R, G, B, A, con desplazamientos en unidades de 0 a 1. Variantes: `Sepia(a)`, `Saturate(a)`, `HueRotate(deg)`, `Brightness(a)`, `Contrast(a)` y `Grayscale(a)`, con las fórmulas de la especificación Filter Effects del W3C.
  - `fun FilterName.steps(): List<FloatArray>`: una matriz por función, en el orden de la cadena CSS de «Global Constraints».
  - `fun applySteps(rgb: FloatArray, steps: List<FloatArray>): FloatArray`: valores de 0 a 1, recortando a [0,1] **después de cada paso**, como hace el navegador.
  - `fun composeForCompose(steps: List<FloatArray>): FloatArray`: el producto de las matrices, con desplazamientos de 0 a 255, para `ColorMatrix` de Compose en las miniaturas.

- [ ] **Paso 1: crear la referencia de Chrome.**
  - `filtros.mjs` pinta cuadrados de 10×10 px con `background:<color>; filter:<css>` para 12 colores (blanco, negro, gris 128, rojo, verde, azul, `#3366E6`, `#F6F5F1`, `#B37A4C`, `#2E7D32`, `#FFC107` y `#7B1FA2`) con cada uno de los 5 filtros que no son Original.
  - Hace una captura con `deviceScaleFactor: 1`, lee el centro de cada cuadrado y escribe `{filtro: {colorHex: [r,g,b]}}`.
  - Run: `cd tools/referencia && node filtros.mjs > ../../app/src/test/resources/filtros-chrome.json`
  - Expected: un JSON con 5 claves de 12 colores cada una.
- [ ] **Paso 2: escribir las pruebas que fallan.**

```kotlin
@RunWith(AndroidJUnit4::class)   // Robolectric: org.json funciona de verdad
class CssFiltersTest {
    private fun rgb(r: Int, g: Int, b: Int) = floatArrayOf(r / 255f, g / 255f, b / 255f)
    private fun out(f: FloatArray) = f.map { (it * 255).roundToInt() }
    @Test fun grayscale_red() { assertEquals(listOf(54, 54, 54), out(applySteps(rgb(255, 0, 0), listOf(CssFn.Grayscale(1f).matrix())))) }
    @Test fun sepia_white() { assertEquals(listOf(255, 255, 239), out(applySteps(rgb(255, 255, 255), listOf(CssFn.Sepia(1f).matrix())))) }
    @Test fun original_isIdentity() { assertEquals(listOf(10, 20, 30), out(applySteps(rgb(10, 20, 30), FilterName.ORIGINAL.steps()))) }
    @Test fun allFilters_matchChrome_within2() {
        val ref = JSONObject(javaClass.getResource("/filtros-chrome.json")!!.readText())
        for (f in FilterName.entries - FilterName.ORIGINAL) for (hex in ref.getJSONObject(f.label).keys()) {
            val c = hex.removePrefix("#").toInt(16); val got = out(applySteps(rgb(c shr 16 and 255, c shr 8 and 255, c and 255), f.steps())); val exp = ref.getJSONObject(f.label).getJSONArray(hex)
            for (i in 0..2) assertTrue("${f.label} $hex canal $i: ${got[i]} vs ${exp.getInt(i)}", abs(got[i] - exp.getInt(i)) <= 2)
        }
    }
}
```

- [ ] **Paso 3: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.render.CssFiltersTest"`
  - Expected: no compila.
- [ ] **Paso 4: implementar `CssFilters.kt`.**
  - Las matrices son las del W3C en espacio sRGB, que es como Chrome aplica los atajos de `filter`.
  - Si `allFilters_matchChrome_within2` falla por espacio de color, se cambia a linealización y se apunta el motivo en el commit.
- [ ] **Paso 5: ejecutar y ver que pasan.**
  - Run: el comando del paso 3.
  - Expected: 4 pruebas superadas.
- [ ] **Paso 6: commit.** `git commit -m "Filtros del prototipo como matrices de color, contrastados con Chrome"`

### Task 7: Encuadre y desenfoque

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/render/{EditTransform.kt, GaussianBlur.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/render/{EditTransformTest.kt, GaussianBlurTest.kt}`

**Interfaces:**
- Produces:
  - `data class SrcRect(val left: Float, val top: Float, val right: Float, val bottom: Float)`, en coordenadas de la imagen de 0 a 1.
  - `fun visibleSourceRect(imageW: Int, imageH: Int, viewW: Int, viewH: Int, zoomPct: Int, panX: Float, panY: Float, blurred: Boolean): SrcRect`
    - Reproduce `object-fit: cover`, `transform: scale(s)` y `transform-origin: panX% panY%` del prototipo, con `s = zoom/100 × (blurred ? 1.06 : 1)`.
    - En coordenadas de la vista, lo visible es `[O·(1−1/s), O + (W−O)/s]` con `O = pan% · W`, y se pasa a la imagen deshaciendo el `cover` centrado.
  - `fun gaussianBlur(argb: IntArray, w: Int, h: Int, sigma: Float): IntArray`: separable, con bordes repetidos y núcleo de radio `ceil(3σ)`.
  - `fun blurSigmaPx(blurCssPx: Int, surfaceWidthPx: Int): Float = blurCssPx * surfaceWidthPx / 412f`

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class EditTransformTest {
    @Test fun square_inTallView_centered() { val r = visibleSourceRect(1000, 1000, 412, 892, 100, 50f, 50f, false); assertEquals(0.5f - 412f / 892 / 2, r.left, 1e-3f); assertEquals(0f, r.top, 1e-3f); assertEquals(1f, r.bottom, 1e-3f) }
    @Test fun zoom200_topLeftOrigin_isTopLeftQuarterOfCover() { val r = visibleSourceRect(892, 892, 412, 892, 200, 0f, 0f, false); val full = visibleSourceRect(892, 892, 412, 892, 100, 0f, 0f, false); assertEquals(full.left, r.left, 1e-3f); assertEquals((full.right - full.left) / 2, r.right - r.left, 1e-3f); assertEquals(0.5f, r.bottom, 1e-3f) }
    @Test fun blurred_zoomsBy106() { val a = visibleSourceRect(1000, 2000, 500, 1000, 100, 50f, 50f, false); val b = visibleSourceRect(1000, 2000, 500, 1000, 100, 50f, 50f, true); assertEquals((a.right - a.left) / 1.06f, b.right - b.left, 1e-3f) }
    @Test fun panorama_inTallView() { val r = visibleSourceRect(10000, 1000, 412, 892, 100, 50f, 50f, false); assertTrue(r.right - r.left < 0.05f); assertEquals(0f, r.top, 1e-3f) }
    @Test fun landscapeSurface() { val r = visibleSourceRect(1080, 2340, 2340, 1080, 100, 50f, 50f, false); assertEquals(0f, r.left, 1e-3f); assertEquals(1f, r.right, 1e-3f); assertTrue(r.bottom - r.top < 0.25f) }
}
class GaussianBlurTest {
    @Test fun uniform_unchanged() { val px = IntArray(64) { 0xFF336699.toInt() }; assertArrayEquals(px, gaussianBlur(px, 8, 8, 3f)) }
    @Test fun sigma0_identity() { val px = IntArray(16) { it * 1000 or (0xFF shl 24) }; assertArrayEquals(px, gaussianBlur(px, 4, 4, 0f)) }
    @Test fun point_spreadsSymmetrically() { val px = IntArray(81) { 0xFF000000.toInt() }; px[40] = -1; val o = gaussianBlur(px, 9, 9, 1.5f); assertEquals(o[39], o[41]); assertEquals(o[31], o[49]); assertTrue((o[40] and 0xFF) > (o[39] and 0xFF)) }
    @Test fun sigma_scalesWithSurface() { assertEquals(24f * 1220 / 412, blurSigmaPx(24, 1220), 1e-3f) }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.render.EditTransformTest" --tests "com.papercliff.app.render.GaussianBlurTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** `EditTransform.kt` y `GaussianBlur.kt` con las firmas de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 9 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Encuadre como en CSS y desenfoque gaussiano"`

### Task 8: Datos: Room, DataStore y repositorios

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/data/{PaperCliffDb.kt, Entities.kt, Daos.kt, Converters.kt, CarouselRepository.kt, EditRepository.kt, SettingsRepository.kt}`, `app/src/main/kotlin/com/papercliff/app/media/MediaRepository.kt` (solo la interfaz y sus tipos; la implementación es de la Tarea 9)
- Create: `app/src/test/kotlin/com/papercliff/app/testing/FakeMediaRepository.kt`
- Modify: `AppGraph.kt` (añade `db`, `carousels`, `edits` y `settings`)
- Test: `app/src/test/kotlin/com/papercliff/app/data/{CarouselRepositoryTest.kt, SettingsRepositoryTest.kt}`

**Interfaces:**
- Consumes: el modelo (Tarea 4), `Rotation` (Tarea 5) y `ThemeMode` (Tarea 2).
- Produces (galería, en `media/MediaRepository.kt`):
  - `data class Album(val ref: AlbumRef, val name: String, val count: Int, val cover: MediaKey?)`
  - `enum class MediaAccess { FULL, PARTIAL, NONE }`
  - `interface MediaRepository { suspend fun access(): MediaAccess; suspend fun albums(): List<Album>; suspend fun items(ref: AlbumRef): List<MediaKey>; suspend fun exists(m: MediaKey): Boolean }`
- Produces (datos):
  - `interface UsageDao { suspend fun add(hourStart: Long, cpuMs: Long, changes: Int); fun since(fromHour: Long): Flow<List<UsageHourEntity>> }`, donde `add` suma a la fila de esa hora o la crea.
  - **Esquema v1:**
    - `carousel(id PK auto, name, target, interval_min, order_mode, transition, trig_unlock, trig_double_tap, trig_charge, wait_screen_off, blur_on_home, album_kind NULL, album_bucket_id NULL, album_name NULL, created_at)`
    - `carousel_item(id PK auto, carousel_id FK→carousel ON DELETE CASCADE, position, media_key)`
    - `media_edit(media_key PK, filter, blur_px, dim_pct, zoom_pct, pan_x, pan_y)`
    - `screen_assignment(screen PK, carousel_id NULL, fixed_media_key NULL)`
    - `rotation_state(carousel_id PK, cycle, idx, last_change_at, temp_media_key NULL, bag TEXT /* claves separadas por \n */)`
    - `usage_hour(hour_start PK, cpu_ms, changes)`
    - El esquema se exporta a `app/schemas/`.
  - `class CarouselRepository(db: PaperCliffDb, media: MediaRepository, clock: Clock)` con:
    - `fun observeCarousels(): Flow<List<Carousel>>`, `fun observeAssignments(): Flow<Map<Screen, ScreenAssignment>>`, `fun observeRotations(): Flow<Map<Long, RotationState>>`
    - `suspend fun get(id: Long): Carousel?`, `suspend fun save(c: Carousel): Long`, `suspend fun delete(id: Long)`
    - `suspend fun assign(carouselId: Long, target: Target)`, `suspend fun assignScreen(screen: Screen, carouselId: Long)`, `suspend fun assignFixed(screen: Screen, media: MediaKey)`
    - `suspend fun resolvedItems(c: Carousel): List<MediaKey>` y `suspend fun current(screen: Screen): MediaKey?`
    - `suspend fun advance(carouselId: Long): MediaKey?`, `suspend fun resetClock(carouselIds: Set<Long>)`
    - `suspend fun applyMedia(media: MediaKey, screens: Set<Screen>, keep: Boolean)`, `suspend fun dropMissing(carouselId: Long, media: MediaKey)`
  - `class EditRepository(db)`: `suspend fun get(m: MediaKey): Edit`, `suspend fun put(m: MediaKey, e: Edit)`, `fun observe(m: MediaKey): Flow<Edit>`
  - `enum class LockScreenMode(val label: String) { AUTO("Automática"), ANIMATED("Animada"), STATIC("Foto fija") }`. No se guarda ninguna «presencia» detectada: `LockPlacement` (Tarea 11) la calcula al momento.
  - `data class Settings(val themeMode: ThemeMode = SYSTEM, val masterDoubleTap: Boolean = true, val masterScreenOffOnly: Boolean = true, val lowBatteryPause: Boolean = true, val lowBatteryThreshold: Int = 20, val lockScreenMode: LockScreenMode = AUTO, val paused: Boolean = false, val pausedRemainingSec: Int = -1, val onboardingDone: Boolean = false)`
  - `class SettingsRepository(dataStore: DataStore<Preferences>)`: `val settings: Flow<Settings>`, `suspend fun update(f: (Settings) -> Settings)`
- **Qué hace `assign` con cada destino:**

  | Destino | Bloqueo | Inicio |
  |---|---|---|
  | BOTH | C | C |
  | LOCK_ONLY | C | `Fixed(lo que se veía en el inicio)`, o `None` |
  | HOME_ONLY | `Fixed(lo que se veía en el bloqueo)`, o `None` | C |
  | DISTINCT | C | sin cambios; si era C, `Fixed(su actual)` |

  Al borrar un carrusel, las pantallas que lo usaban quedan en `None`. Si una pantalla no tiene carrusel (`Fixed` o `None`), `applyMedia` la deja en `Fixed(media)`.

- [ ] **Paso 1: escribir las pruebas que fallan** (Robolectric, con la base de datos en memoria).

```kotlin
@RunWith(AndroidJUnit4::class)
class CarouselRepositoryTest {
    // setUp: Room.inMemoryDatabaseBuilder + FakeMediaRepository + reloj fijo en 1_000
    @Test fun save_thenObserve_keepsItemOrder() = runTest { val id = repo.save(Carousel(name = "Viajes", items = keys(3))); assertEquals(keys(3), repo.observeCarousels().first().single { it.id == id }.items) }
    @Test fun assign_both_setsBoth() = runTest { /* … */ assertEquals(mapOf(LOCK to CarouselRef(id), HOME to CarouselRef(id)), repo.observeAssignments().first()) }
    @Test fun assign_lockOnly_freezesHomeOnItsCurrentImage() = runTest { /* inicio con B mostrando b2; assign(A, LOCK_ONLY) */ assertEquals(Fixed(MediaKey("b2")), repo.observeAssignments().first()[HOME]) }
    @Test fun assign_distinct_keepsOtherHome() = runTest { /* inicio con B; assign(A, DISTINCT) */ assertEquals(CarouselRef(b), repo.observeAssignments().first()[HOME]) }
    @Test fun applyMedia_keep_insertsAfterCurrent_inBothScreens() = runTest { /* bloqueo A y inicio B; applyMedia(x, {LOCK, HOME}, keep = true) */ assertEquals(x, repo.current(LOCK)); assertEquals(x, repo.current(HOME)); assertTrue(x in repo.get(a)!!.items) }
    @Test fun applyMedia_noCarousel_assignsFixed() = runTest { repo.applyMedia(x, setOf(LOCK), keep = true); assertEquals(Fixed(x), repo.observeAssignments().first()[LOCK]) }
    @Test fun dropMissing_removesItem_keepsCurrentValid() = runTest { /* actual = m2; dropMissing(m2) */ assertFalse(MediaKey("m2") in repo.get(id)!!.items); assertNotNull(repo.current(LOCK)) }
    @Test fun delete_clearsAssignments() = runTest { /* … */ assertEquals(ScreenAssignment.None, repo.observeAssignments().first()[LOCK]) }
    @Test fun rotation_survivesReopen() = runTest { /* advance(); cerrar la BD; abrir otra sobre el mismo archivo */ assertEquals(before, reopened.current(LOCK)) }
}
@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest { @Test fun defaults_matchSpec() = runTest { assertEquals(Settings(), repo.settings.first()) } }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.data.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar las entidades, los DAO y los repositorios** con las firmas de arriba.
  - `advance` usa `Rotation.next` con los `resolvedItems` actuales y guarda el estado en una transacción.
  - `current(screen)` resuelve la asignación: carrusel → `Rotation.current`, `Fixed` → su `media` y `None` → `null`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 10 pruebas superadas y `app/schemas/…/1.json` generado.
- [ ] **Paso 5: commit.** `git commit -m "Datos: Room, DataStore y repositorios"` (incluido `app/schemas`)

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

### Task 10: Renderizador OpenGL compartido

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/render/gl/{EglCore.kt, GlSurfaces.kt, Shaders.kt, WallpaperRenderer.kt}`, `app/src/main/kotlin/com/papercliff/app/render/RenderFrame.kt`
- Test: `app/src/androidTest/kotlin/com/papercliff/app/render/gl/WallpaperRendererTest.kt`

**Interfaces:**
- Consumes: `SrcRect` (Tarea 7), `FilterName.steps()` y `applySteps` (Tarea 6), `Transition` (Tarea 4).
- Produces:
  - `data class RenderFrame(val bitmap: Bitmap, val src: SrcRect, val steps: List<FloatArray>, val dim: Float)`: `bitmap` ya viene desenfocado si hace falta; `dim` va de 0 a 0,6.
  - `class EglCore { fun makeCurrent(surface: EGLSurface); fun createWindowSurface(surface: Any): EGLSurface; fun createOffscreen(w: Int, h: Int): EGLSurface; fun swap(surface: EGLSurface); fun release() }`
  - `class WallpaperRenderer` (se usa en un hilo con contexto EGL actual):
    - `fun show(to: RenderFrame, transition: Transition, animate: Boolean, startNanos: Long)`
    - `fun draw(w: Int, h: Int, nowNanos: Long): Boolean`: devuelve `true` mientras dura una transición.
    - `fun release()`
  - `object TransitionSpec { const val FADE_MS = 1100L; const val ZOOM_MS = 1100L; const val ZOOM_FROM = 1.08f }`
  - El *fragment shader* aplica hasta 4 matrices seguidas, recortando a [0,1] tras cada una, después el atenuado (`rgb *= 1−dim`) y después la mezcla de transición. «Zoom suave» escala la entrante con *ease-out*.

- [ ] **Paso 1: escribir las pruebas instrumentadas que fallan** (superficie fuera de pantalla de 4×4, `glReadPixels`).

```kotlin
@RunWith(AndroidJUnit4::class)
class WallpaperRendererTest {
    @Test fun mono_matchesCpuReference() { val px = renderSolid(0xFFFF0000, FilterName.MONO.steps(), dim = 0f); val exp = applySteps(floatArrayOf(1f, 0f, 0f), FilterName.MONO.steps()); assertRgbNear(exp, px, 2) }
    @Test fun dim30() { assertRgbNear(floatArrayOf(.7f, .7f, .7f), renderSolid(0xFFFFFFFF, emptyList(), dim = .3f), 2) }
    @Test fun fadeHalfway_mixes() { assertRgbNear(floatArrayOf(.5f, 0f, .5f), renderFade(0xFFFF0000, 0xFF0000FF, elapsedMs = 550), 3) }
    @Test fun cut_isImmediate() { assertRgbNear(floatArrayOf(0f, 0f, 1f), renderTransition(0xFFFF0000, 0xFF0000FF, Transition.CUT, elapsedMs = 0), 1) }
    @Test fun srcRect_cropsLeftHalf() { assertRgbNear(floatArrayOf(0f, 0f, 0f), renderSplit(left = 0xFF000000, right = 0xFFFFFFFF, src = SrcRect(0f, 0f, .5f, 1f)), 1) }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.render.gl.WallpaperRendererTest`
  - Expected: no compila.
- [ ] **Paso 3: implementar** `EglCore`, las superficies, los *shaders* y `WallpaperRenderer` con OpenGL ES 2.0, con las firmas de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 5 pruebas superadas en el emulador.
- [ ] **Paso 5: commit.** `git commit -m "Renderizador GL compartido: filtros, atenuado, recorte y transiciones"`

### Task 11: Lógica del motor (sin Android)

> Antes de empezar, leer `docs/superpowers/fase0-resultados.md` (ver «Global Constraints»).

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/engine/{EngineModels.kt, EngineController.kt, DoubleTapDetector.kt, LockPlacement.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/engine/{EngineControllerTest.kt, DoubleTapDetectorTest.kt, LockPlacementTest.kt}`

**Interfaces:**
- Consumes: `Rhythm`, `Screen`, `Transition` y `Clock` (Tarea 4), y `LockScreenMode` (Tarea 8).
- Produces:
  - `enum class LockMode { ANIMATED, STATIC }`
  - `data class ScreenPlan(val carouselId: Long, val rhythm: Rhythm, val lastChangeAt: Long, val itemCount: Int)`
  - `data class EngineConfig(val lock: ScreenPlan?, val home: ScreenPlan?, val paused: Boolean, val masterDoubleTap: Boolean, val masterScreenOffOnly: Boolean, val lowBatteryPause: Boolean, val lowBatteryThreshold: Int, val lockMode: LockMode)`
  - `sealed interface EngineEvent { ScreenOn; ScreenOff; data class Visible(val visible: Boolean, val keyguard: Boolean); UserPresent; PowerConnected; DoubleTap; Tick; data class Skip(val screens: Set<Screen>); data class Battery(val pct: Int, val charging: Boolean) }`
  - `sealed interface EngineAction { data class Advance(val carouselIds: Set<Long>, val animate: Boolean, val transition: Transition); data class ScheduleTick(val atMillis: Long); CancelTick; NotifyColors; WriteStaticLock; data class ResetClock(val carouselIds: Set<Long>); data class BatteryPaused(val paused: Boolean) }`
  - `class EngineController(clock: Clock) { fun handle(e: EngineEvent, c: EngineConfig): List<EngineAction>; val pending: Set<Long> }`
  - `class DoubleTapDetector(slopPx: Float, timeoutMs: Long = 300, maxTapMs: Long = 250) { fun onTouch(action: Int, x: Float, y: Float, t: Long): Boolean }`
  - `object LockPlacement { fun resolve(mode: LockScreenMode, sdkInt: Int, engineFlags: Int?, lockWallpaperId: Int): LockMode }`. Con `ANIMATED` o `STATIC` en el ajuste, se usa eso. Con `AUTO`:
    - Si `sdkInt >= 34` y hay `engineFlags`: ANIMATED si incluyen `FLAG_LOCK` (2); si no, STATIC.
    - Si no: ANIMATED si `lockWallpaperId == -1` (el bloqueo no tiene fondo propio y muestra el nuestro); si no, STATIC.
    - Datos reales de la Fase 0: el emulador con «ambas» da flags 3; el POCO con HyperOS da flags 1 y el bloqueo tiene su propio id.
- **Reglas** (cada una tiene su prueba en el paso 1). «Vence» quiere decir `itemCount > 1 && now − lastChangeAt ≥ interval`, sin pausa ni pausa por batería. «Espera» quiere decir `waitScreenOff || masterScreenOffOnly`.
  - **R1.** Si vence con su pantalla visible y no espera → `Advance(animate = true)`.
  - **R2.** Si vence con su pantalla visible y espera → queda en `pending` y se aplica en `ScreenOff` con `animate = false`.
  - **R3.** En `ScreenOn`, lo que venció con la pantalla apagada y espera → `Advance(animate = false)`. Lo que venció y no espera → `Advance(animate = true)` en el siguiente `Visible(true)`.
  - **R4.** El bloqueo que vence mientras se ve el inicio → `Advance(animate = false)` en el siguiente `Tick` o `ScreenOff`.
  - **R5.** Con `UserPresent`, los carruseles con `trig.unlock` y al menos 60 000 ms desde su último cambio avanzan: el del inicio con `animate = true` y el del bloqueo con `animate = false`. Si es el mismo carrusel, un solo `Advance(animate = true)`.
  - **R6.** `DoubleTap` sin bloqueo, con `masterDoubleTap` y el `trig.doubleTap` del carrusel del inicio → `Advance({inicio}, true)`.
  - **R7.** `PowerConnected` con `trig.charge` → `Advance` (animado si su pantalla se ve).
  - **R8.** `Skip(screens)` → `Advance(animate = visible)`, también en pausa.
  - **R9.** En pausa no hay ningún avance automático (intervalo, desbloqueo ni cargador).
  - **R10.** `Battery(pct < umbral, charging = false)` con `lowBatteryPause` → `BatteryPaused(true)` y se comporta como R9. Al cargar o al pasar del umbral → `BatteryPaused(false)`.
  - **R11.** Con la pantalla encendida, `ScheduleTick` en el próximo vencimiento futuro de cualquier plan, se vea o no y espere o no: así el cambio que queda pendiente se ve a su hora en Inicio y en el widget. Nunca en un vencimiento ya pasado, para no entrar en un bucle. Si no hay ninguno, `CancelTick`. (Cambiada en la revisión final: antes era solo para la pantalla visible que no espera, y con «Esperar», que viene activado por defecto, no había ningún `Tick` con la pantalla encendida.)
  - **R12.** Un cambio con la pantalla encendida deja los colores pendientes, y `ScreenOff` emite `NotifyColors`. Un cambio en `ScreenOff` emite `NotifyColors` en ese momento.
  - **R13.** Con `lockMode = STATIC`, el bloqueo solo avanza en `ScreenOff` y, después de ese `Advance`, emite `WriteStaticLock`.
  - **R14.** Si `now < lastChangeAt − 60 000` (el reloj fue hacia atrás) → `ResetClock`, y no vence.
  - **R15.** Con `lockMode = STATIC`, el motor solo se ve en el inicio. Un `Visible(true, keyguard = true)` cuenta como inicio visible: en HyperOS ocurre durante la animación de desbloqueo.

- [ ] **Paso 1: escribir las pruebas que fallan.** Hay una por regla, con estos nombres y lo que comprueban:
  - `dueWhileVisible_noWait_advancesAnimated` (R1)
  - `dueWhileVisible_wait_pendingUntilScreenOff` (R2)
  - `dueDuringOff_wait_silentAtScreenOn` y `dueDuringOff_noWait_animatedAtVisible` (R3)
  - `lockDueWhileOnHome_silent` (R4)
  - `unlock_afterMinute_homeAnimated_lockSilent`, `unlock_withinMinute_ignored` y `unlock_sameCarousel_singleAdvance` (R5)
  - `doubleTap_enabled_advancesHome`, `doubleTap_masterOff_ignored`, `doubleTap_carouselOff_ignored` y `doubleTap_onKeyguard_ignored` (R6)
  - `charger_trigger_advances` (R7)
  - `skip_worksWhilePaused` (R8)
  - `paused_blocksAutomatic` (R9)
  - `lowBattery_pausesAndResumesOnCharge` (R10)
  - `tick_screenOn_atNextFutureDue`, `tick_wait_atEachFutureDue_neverPast` y `singleItem_noTick_noAdvance` (R11; las dos primeras sustituyen en la revisión final a `tick_onlyForVisibleNoWait_atNextDue`)
  - `colors_notifiedAtScreenOff` y `changeAtScreenOff_notifiesNow` (R12)
  - `staticLock_advancesOnlyAtScreenOff_thenWrites` (R13)
  - `clockBackwards_resetsLastChange` (R14)
  - `staticLock_visibleWithKeyguard_countsAsHome` (R15)

  Por ejemplo:

```kotlin
@Test fun dueWhileVisible_noWait_advancesAnimated() {
    val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, interval = 10, wait = false, last = 0))
    ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * 60_000L
    assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(Tick, cfg).filterIsInstance<Advance>())
}
```

  `DoubleTapDetectorTest`:
  - `twoQuickTaps_true`: los segundos `UP` a menos de 300 ms.
  - `slowTaps_false`: a 400 ms.
  - `farApart_false`: a 100 px con `slop` de 48.
  - `longPressThenTap_false`: el primero dura 600 ms.

  `LockPlacementTest`:
  - `auto_api36_flagsHomeOnly_isStatic` (flags 1, el caso del POCO).
  - `auto_api36_flagsBoth_isAnimated` (flags 3, el caso del emulador).
  - `auto_api33_noSeparateLock_isAnimated` (`lockWallpaperId = -1`).
  - `auto_api33_separateLock_isStatic` (`lockWallpaperId = 46`).
  - `manual_overridesAuto` (`STATIC` con flags 3 → STATIC).
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** `EngineController`, `DoubleTapDetector` y `LockPlacement` con las firmas y reglas de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 32 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Lógica del motor: cuándo cambiar, disparadores, pausa, colores y plan B"`

### Task 12: El fondo animado (servicio del sistema)

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/engine/{PaperCliffWallpaperService.kt, EngineHub.kt, FrameSource.kt, BitmapLoader.kt, BlurCache.kt, StaticLockWriter.kt, RenderLoop.kt}`, `app/src/main/res/xml/paper_cliff_wallpaper.xml`, `app/src/main/res/drawable/wallpaper_thumb.xml`
- Create: `app/src/debug/kotlin/com/papercliff/app/debug/DebugSeedReceiver.kt` y `app/src/debug/AndroidManifest.xml`. Es solo para la compilación de depuración: crea un carrusel con las `n` fotos más recientes, sin pasar por la interfaz.
- Modify: `AndroidManifest.xml` (el servicio con `BIND_WALLPAPER`, el `intent-filter` y `meta-data`; `SET_WALLPAPER`) y `AppGraph.kt` (añade `engineHub`)
- Test: `app/src/test/kotlin/com/papercliff/app/engine/{EngineHubTest.kt, FrameSourceTest.kt}`, `app/src/androidTest/kotlin/com/papercliff/app/engine/BitmapLoaderTest.kt`

**Interfaces:**
- Consumes: `EngineController`, `DoubleTapDetector` y `LockPlacement` (Tarea 11); `WallpaperRenderer`, `EglCore` y `RenderFrame` (Tarea 10); `CarouselRepository`, `EditRepository` y `SettingsRepository` (Tarea 8); `visibleSourceRect`, `gaussianBlur` y `blurSigmaPx` (Tarea 7); `FilterName.steps()` (Tarea 6).
- Produces:
  - `enum class EngineProblem { NO_ITEMS, NO_PERMISSION }`
  - `data class EngineStatus(val active: Boolean, val paused: Boolean, val batteryPaused: Boolean, val pending: Set<Screen>, val lockMode: LockMode, val problem: EngineProblem?)`
  - `interface EngineListener { fun onSkip(screens: Set<Screen>); fun onReload() }`
  - `class EngineHub { val status: StateFlow<EngineStatus>; fun skip(screens: Set<Screen> = setOf(Screen.LOCK, Screen.HOME)); fun reload(); internal fun attach(l: EngineListener); internal fun detach(l: EngineListener); internal fun publish(s: EngineStatus) }`
  - `fun interface ImageSource { suspend fun load(m: MediaKey, w: Int, h: Int): Bitmap? }`
  - `class BitmapLoader(context: Context) : ImageSource`: usa `ImageDecoder` con `setTargetSampleSize` o `setTargetSize`, de modo que el lado corto de la imagen quede ≥ que el de la superficie y nunca más del doble. Devuelve `null` con `FileNotFoundException` o `SecurityException`.
  - `class BlurCache`: `fun blurred(m: MediaKey, src: Bitmap, sigmaPx: Float): Bitmap`. Trabaja a 1/4 de tamaño con `sigma/4` y guarda en LRU los 2 últimos.
  - `class StaticLockWriter(context: Context) { fun write(b: Bitmap): Boolean; fun clear(): Boolean }`: `setBitmap(…, FLAG_LOCK)` y `clear(FLAG_LOCK)`, ambos dentro de `try/catch(Throwable)`.
  - `data class LoadedFrame(val media: MediaKey, val frame: RenderFrame)`
  - `class FrameSource(repo: CarouselRepository, edits: EditRepository, images: ImageSource, blur: BlurCache)`. No necesita superficie, así que se prueba sin el motor:
    - `suspend fun current(screen: Screen, w: Int, h: Int, homeBlur: Boolean): LoadedFrame?`: si una foto no carga, llama a `repo.dropMissing`, vuelve a intentarlo con la siguiente y, si no queda ninguna, devuelve `null`.
    - `suspend fun preloadNext(screen: Screen, w: Int, h: Int)`: deja preparada la siguiente (`Rotation.upcoming(…, 1)`). En memoria solo se guardan la actual y la siguiente de cada pantalla.
  - `class PaperCliffWallpaperService : WallpaperService`, con el motor interno `PaperCliffEngine`, que usa `FrameSource`.
- **Comportamiento del motor:**
  - Registra un receptor dinámico de `SCREEN_ON`, `SCREEN_OFF`, `USER_PRESENT` y `POWER_CONNECTED`, y lee `ACTION_BATTERY_CHANGED`.
    - En API 33+ se registra con `Context.RECEIVER_EXPORTED`, porque con `NOT_EXPORTED` no llega `USER_PRESENT`, que lo envía SystemUI (Fase 0). El receptor va en el servicio, no en cada motor, para no recibir cada suceso dos veces cuando hay vista previa.
    - `onCommand("android.wallpaper.keyguardgoingaway")` cuenta como `UserPresent`. Llega ≈1 s antes que el `USER_PRESENT` real, que se ignora si aparece en los 3 s siguientes. Así la transición coincide con la animación de desbloqueo.
    - `onCommand("android.wallpaper.tap")` también alimenta el `DoubleTapDetector`, igual que `onTouchEvent`. Si llegan los dos para un mismo toque (con menos de 50 ms de diferencia), cuenta como uno.
  - Pasa cada suceso a `EngineController.handle` y ejecuta sus acciones:
    - `Advance` → `repo.advance` y renderizado con transición.
    - `ScheduleTick` → `Handler.postAtTime`.
    - `NotifyColors` → `notifyColorsChanged()`.
    - `WriteStaticLock` → `StaticLockWriter`.
    - `ResetClock` → `repo.resetClock`.
  - **`LockMode`:** `LockPlacement.resolve(settings.lockScreenMode, SDK_INT, wallpaperFlags (API 34+), WallpaperManager.getWallpaperId(FLAG_LOCK))`. Se recalcula al crear el motor, al hacerse visible y en `onWallpaperFlagsChanged`.
  - **Qué carrusel dibuja:**
    - Con `LockMode.STATIC`: siempre el del inicio. El bloqueo lo lleva el plan B.
    - Con ANIMATED en API 34+: si `getWallpaperFlags()` es solo `FLAG_LOCK` o solo `FLAG_SYSTEM`, eso decide.
    - Con ANIMATED, si tiene los dos o en versiones anteriores: decide `isKeyguardLocked`, con el bloqueo activo `LOCK` y si no `HOME`.
    - En el inicio, si el carrusel tiene `blurOnHome`, dibuja la versión desenfocada con `blurSigmaPx(12, w)`.
  - **Carga:** los fotogramas salen de `FrameSource.current`. Con 0 fotos → `problem = NO_ITEMS` y se dibuja un fondo liso `bg`.
  - Después de cada cambio, y al apagarse la pantalla, se llama a `FrameSource.preloadNext`. En `onSurfaceChanged` se vuelve a cargar al nuevo tamaño, porque la pantalla puede girar o cambiar en tabletas y plegables.
  - `onComputeColors` devuelve `WallpaperColors.fromBitmap` del fondo actual, a escala de 64 px.
  - Los motores con `isPreview` dibujan pero no cambian el estado.
  - Escribe en logcat con la etiqueta `PaperCliff`: `motor visible=<b> bloqueo=<b>`, `cambio carrusel=<id> item=<clave> animado=<b>` y `planB escrito=<b>`.
- **XML del fondo:** `android:settingsActivity="com.papercliff.app.MainActivity"`, la descripción «Fondos que cambian solos» y la miniatura.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class EngineHubTest {
    @Test fun skip_reachesAttachedListener() { val hub = EngineHub(); var got: Set<Screen>? = null; hub.attach(object : EngineListener { override fun onSkip(s: Set<Screen>) { got = s }; override fun onReload() {} }); hub.skip(); assertEquals(setOf(LOCK, HOME), got) }
    @Test fun noEngine_statusInactive() { assertFalse(EngineHub().status.value.active) }
}
@RunWith(AndroidJUnit4::class)
class FrameSourceTest {
    @Test fun loadFailure_dropsAndShowsNext() = runTest { /* ImageSource falso que da null para m2; actual = m2 */ val f = source.current(LOCK, 100, 200, false); assertEquals(MediaKey("m3"), f!!.media); assertFalse(MediaKey("m2") in repo.get(id)!!.items) }
    @Test fun allMissing_isNull() = runTest { /* ImageSource que siempre da null */ assertNull(source.current(LOCK, 100, 200, false)) }
}
```

  La prueba instrumentada `BitmapLoaderTest.huge_isDecodedAtTargetSize` genera un JPEG de 8000×6000 en `cacheDir`, lo carga para 1220×2712 y comprueba que el lado corto está entre 1220 y 2440. `missing_isNull` comprueba que un URI inexistente da `null`.
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.EngineHubTest" --tests "com.papercliff.app.engine.FrameSourceTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** todo lo de esta tarea con las firmas y el comportamiento de arriba.
  - `DebugSeedReceiver` acepta `--ei n`, `--ei interval` y `--ez wait`. Crea el carrusel «Prueba» con destino BOTH y llama a `engineHub.reload()`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2 y `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.engine.BitmapLoaderTest`.
  - Expected: 4 pruebas JVM y 2 instrumentadas superadas.
- [ ] **Paso 5: comprobar a mano en el emulador.**
  - Preparar los datos:
    - Copiar 3 fotos al emulador con `adb push foto1.jpg foto2.jpg foto3.jpg /sdcard/Pictures/` y avisar a la galería con `adb shell content call --uri content://media/external/file --method scan_volume --arg external_primary`.
    - Conceder el permiso de fotos con `adb shell pm grant com.papercliff.app android.permission.READ_MEDIA_IMAGES`.
    - Crear el carrusel con `adb shell am broadcast -n com.papercliff.app/.debug.DebugSeedReceiver --ei n 3 --ei interval 1 --ez wait false`.
    - Run: `adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT com.papercliff.app/.engine.PaperCliffWallpaperService` y establecer el fondo.
    - Expected (`adb logcat -s PaperCliff`): `motor visible=true bloqueo=false` y, al minuto, `cambio … animado=true`.
  - Con «Esperar» activado: el cambio llega con `animado=false` tras `adb shell input keyevent 26`.
- [ ] **Paso 6: commit.** `git commit -m "Fondo animado: motor, carga de fotos, plan B del bloqueo y puente con la app"`

### Task 13: Navegación, barra inferior y componentes

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/ui/nav/{Route.kt, AppNavigator.kt, BottomBar.kt}`, `app/src/main/kotlin/com/papercliff/app/ui/PaperCliffRoot.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/ui/components/{PcSwitch.kt, Segmented.kt, PcChip.kt, PcSheet.kt, Toasts.kt, PrimaryButton.kt, Placeholder.kt, MediaImage.kt}`
- Modify: `MainActivity.kt` (muestra `PaperCliffRoot`)
- Test: `app/src/test/kotlin/com/papercliff/app/ui/nav/AppNavigatorTest.kt`, `app/src/test/kotlin/com/papercliff/app/ui/components/PcSwitchTest.kt`

**Interfaces:**
- Produces:
  - `sealed interface Route { Home; Explore; Schedule; Settings; Welcome; Perms; Start; Incompatible; Credits; data class Create(val editId: Long? = null, val preselected: List<MediaKey> = emptyList()); data class Preview(val media: MediaKey, val from: Route) }`
  - `class AppNavigator(start: Route) { val stack: StateFlow<List<Route>>; fun go(r: Route); fun tab(r: Route); fun back(): Boolean; fun replaceAll(r: Route) }`
  - `@Composable fun BottomBar(current: Route, onTab: (Route) -> Unit)`: Inicio/home, Explorar/explore, Horario/schedule y Ajustes/settings. Mide 86 dp con relleno `8,10,max(24.dp, inset de navegación)` y fondo `bg` al 94 % con desenfoque. La pestaña activa usa `accSoft`, el icono relleno y peso 600.
  - `@Composable fun PcSwitch(checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier)`: pista de 46×28 en `acc`/`off` y pomo de 22 dp en x = 21 o 3.
  - `@Composable fun Segmented(options: List<String>, selected: String, onSelect: (String) -> Unit, icons: List<String>? = null)`
  - `@Composable fun PcChip(label: String, selected: Boolean, onClick: () -> Unit, style: ChipStyle = ChipStyle.Ink, icon: String? = null, trailing: String? = null)`, con `enum class ChipStyle { Ink, Accent }`.
  - `@Composable fun PcSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit)`
  - `class ToastState { fun show(text: String) }` y `@Composable fun ToastHost(state: ToastState, bottom: Dp)`. Dura 2,6 s y se coloca a 100 dp si hay barra, a 112 en Crear y a 28 en el resto.
  - `@Composable fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, icon: String? = null, height: Dp = 56.dp)`
  - `val LocalMediaPainter: ProvidableCompositionLocal<@Composable (MediaKey) -> Painter>`: en la app, Coil `rememberAsyncImagePainter`; en las pruebas, `demo:<id>` desde los recursos.
  - `@Composable fun Placeholder(text: String)`.
- `tab()` deja la pila solo con esa pestaña. `back()` en una pestaña que no es Inicio vuelve a Inicio, y en Inicio devuelve `false` (la actividad se cierra).

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class AppNavigatorTest {
    @Test fun go_then_back() { val n = AppNavigator(Route.Home); n.go(Route.Create()); assertTrue(n.back()); assertEquals(listOf(Route.Home), n.stack.value) }
    @Test fun tab_resetsStack() { val n = AppNavigator(Route.Home); n.go(Route.Create()); n.tab(Route.Settings); assertEquals(listOf(Route.Settings), n.stack.value) }
    @Test fun back_fromSettingsTab_goesHome_thenFalse() { val n = AppNavigator(Route.Home); n.tab(Route.Settings); assertTrue(n.back()); assertEquals(listOf(Route.Home), n.stack.value); assertFalse(n.back()) }
}
@RunWith(AndroidJUnit4::class)
class PcSwitchTest { @get:Rule val c = createComposeRule(); @Test fun toggles() { var on by mutableStateOf(false); c.setContent { PcSwitch(on, { on = !on }, Modifier.testTag("s")) }; c.onNodeWithTag("s").assertIsOff().performClick(); assertTrue(on) } }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.nav.*" --tests "com.papercliff.app.ui.components.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar.** Las medidas y los colores salen de los elementos equivalentes del prototipo.
  - `PaperCliffRoot`: decide la ruta inicial (Welcome o Home, según `settings.onboardingDone`), dibuja la ruta actual y aplica el tema de `settings.themeMode`. La Tarea 14 añade Incompatible.
  - Explorar y Horario: `Placeholder` con los textos de «Global Constraints».
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 4 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Navegación, barra inferior y componentes del prototipo"`

### Task 14: Bienvenida, permisos y teléfonos no compatibles

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/system/LiveWallpaper.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/ui/onboarding/{WelcomeScreen.kt, PermsScreen.kt, StartScreen.kt, IncompatibleScreen.kt, OnboardingViewModel.kt}`
- Modify: `app/src/main/kotlin/com/papercliff/app/ui/PaperCliffRoot.kt`. Si `!LiveWallpaper.isSupported`, la ruta inicial es `Route.Incompatible` y no se puede salir de ella.
- Modify: `AndroidManifest.xml` (añade `POST_NOTIFICATIONS`). La fila «Notificaciones» lo pide en API 33+; en versiones anteriores ya cuenta como concedido.
- Modify: `app/src/test/kotlin/com/papercliff/app/SmokeTest.kt`. En `@Before` hace `shadowOf(packageManager).setSystemFeature(FEATURE_LIVE_WALLPAPER, true)`, porque Robolectric no la trae activada.
- Test: `app/src/test/kotlin/com/papercliff/app/ui/onboarding/{OnboardingViewModelTest.kt, OnboardingScreenshotTest.kt}`

**Interfaces:**
- Consumes: `MediaPermissions` (Tarea 9), `SettingsRepository` (Tarea 8), componentes y `AppNavigator` (Tarea 13), `ReferenceCompare` (Tarea 3).
- Produces:
  - `object LiveWallpaper { fun isSupported(pm: PackageManager): Boolean; fun isActive(context: Context): Boolean; fun chooserIntent(context: Context): Intent }`
  - `data class PermRow(val key: String, val title: String, val why: String, val granted: Boolean, val button: String)`
  - `data class PermsUi(val required: List<PermRow>, val optional: List<PermRow>, val footer: String, val canContinue: Boolean)`
  - `class OnboardingViewModel(...) { val perms: StateFlow<PermsUi>; fun refresh(photosGranted: Boolean, wallpaperActive: Boolean, notificationsGranted: Boolean) }`
- **Textos nuevos:**
  - Pie: «Faltan N obligatorios», «Falta 1 obligatorio» o «Todo listo».
  - Pantalla de incompatible: título «Este teléfono no admite fondos animados» y texto «Paper Cliff necesita esa función de Android para cambiar el fondo sola. Tu teléfono la trae desactivada de fábrica.».
- **Bienvenida:** cinco tarjetas con las imágenes `1050, 1022, 1043, 1055, 1041`, que se incluyen en `res/drawable-nodpi/` en webp. Giran cada 2,75 s con una transición de 0,9 s y la tabla de posiciones `SL` del prototipo.
- **«Fondo animado» → «Activar»:** abre `chooserIntent`. Al volver (`ON_RESUME`) se comprueba `isActive`.
- **«Con mis fotos»** → `Route.Create()`. «Saltar por ahora» → Home. Las dos rutas guardan `onboardingDone = true`.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class OnboardingViewModelTest {
    @Test fun bothMissing() { vm.refresh(false, false, false); assertEquals("Faltan 2 obligatorios", vm.perms.value.footer); assertFalse(vm.perms.value.canContinue) }
    @Test fun oneMissing() { vm.refresh(true, false, false); assertEquals("Falta 1 obligatorio", vm.perms.value.footer) }
    @Test fun allRequired() { vm.refresh(true, true, false); assertEquals("Todo listo", vm.perms.value.footer); assertTrue(vm.perms.value.canContinue) }
    @Test fun wallpaperRow_textsFromSpec() { vm.refresh(false, false, false); val r = vm.perms.value.required[1]; assertEquals("Fondo animado", r.title); assertEquals("Para cambiar el fondo a tiempo, aunque la app esté cerrada.", r.why); assertEquals("Activar", r.button) }
}
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w412dp-h892dp-xhdpi")
class OnboardingScreenshotTest {
    @Test fun bienvenida_claro() = matches("bienvenida-claro") { WelcomeScreen(phase = 0, onStart = {}) }
    // y lo mismo para bienvenida-oscuro, permisos-claro/oscuro (nada concedido) y primer-paso-claro/oscuro
    @Test fun incompatible_whenNoFeature() { shadowOf(pm).setSystemFeature(FEATURE_LIVE_WALLPAPER, false); /* PaperCliffRoot */ compose.onNodeWithText("Este teléfono no admite fondos animados").assertExists() }
}
```

  `matches(nombre)` captura con Roborazzi en `build/capturas/<nombre>.png` y llama a `ReferenceCompare.assertMatches` contra `design/referencia/capturas/<nombre>.png`. Es una ayuda compartida en `testing/ScreenshotRule.kt` que se crea en esta tarea.
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.onboarding.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** las pantallas y el ViewModel. La disposición, las medidas y los textos son los del prototipo con los cambios (a) y (b) de la Tarea 3.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 11 pruebas superadas.
  - Si una captura falla, se mira `build/capturas/*-diff.png` y se corrige la pantalla, no el umbral.
- [ ] **Paso 5: commit.** `git commit -m "Bienvenida, permisos y aviso de teléfono no compatible"`

### Task 15: Inicio

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/ui/home/{HomeScreen.kt, HomeViewModel.kt, HomeUiState.kt, HeroStack.kt, CountdownBlock.kt, CarouselCard.kt, MyCarousels.kt}`
- Create: `app/src/test/kotlin/com/papercliff/app/testing/DemoState.kt`, `app/src/test/resources/demo/*.webp` (copia de `design/img/`)
- Test: `app/src/test/kotlin/com/papercliff/app/ui/home/{HomeViewModelTest.kt, HomeScreenshotTest.kt}`

**Interfaces:**
- Consumes: `CarouselRepository`, `EditRepository`, `SettingsRepository` (Tarea 8); `EngineHub` y `EngineStatus` (Tarea 12); `Rotation.upcoming` (Tarea 5); formatos (Tarea 4); `composeForCompose` (Tarea 6); componentes (Tarea 13).
- Produces:
  - `data class HomeUiState(val target: Screen, val live: LiveState, val hero: MediaKey?, val next: MediaKey?, val after: MediaKey?, val edits: Map<MediaKey, Edit>, val heroPos: String, val countdown: String, val countdownLabel: String, val nextIn: String, val afterIn: String, val progress: Float, val rhythmLine: String, val dblHint: String, val cardTitle: String, val carouselName: String, val carouselMeta: String, val chips: Triggers, val myCarousels: List<MyCarouselUi>, val batteryLine: String, val banner: Banner?)`
  - `enum class LiveState { RUNNING, PAUSED }` y `sealed interface Banner { NotActive; NoItems(name: String); BatteryPaused; PendingScreenOff }`
  - `data class MyCarouselUi(val id: Long, val name: String, val count: String, val cover: MediaKey?, val badge: String?, val active: Boolean)`
  - `class HomeViewModel(..., isWallpaperActive: () -> Boolean)`: `val state: StateFlow<HomeUiState>`, `fun onResume()`, `fun setTarget(s: Screen)`, `fun togglePause()`, `fun skip()`, `fun toggleTrigger(t: TriggerKind)`, `fun pickCarousel(id: Long)`, `fun heroDoubleTap()`. Los textos de aviso se exponen en `val toasts: Flow<String>`. En la app, `isWallpaperActive` es `{ LiveWallpaper.isActive(context) }`.
  - `object DemoState`, solo en pruebas. Copia el `state` inicial del prototipo:
    - Carruseles «Costa al amanecer» `[1050,1057,1055,1049,16,1041,1061,13,1015,1052,14,1051]` (índice 3), «Calma» `[1056,1068,1081,1064,1021,1000]` (índice 1), «Ciudad», «Noche» y «Acantilados» con sus ids.
    - Bloqueo con Costa e inicio con Calma; cada 10 min, aleatorio, con la bolsa en el mismo orden de la lista.
    - `lastChangeAt = ahora − 138 s`, para que queden 462 s; el reloj marca 2026-11-27 09:41.
- **Textos** del prototipo y de este plan:
  - «En curso» / «En pausa»; «Próximo cambio» / «En pausa».
  - «SIGUIENTE en mm:ss» y «DESPUÉS en mm:ss».
  - «Doble toque = cambiar».
  - Tarjeta «En bloqueo» / «En inicio»; insignias «Ambas», «Bloqueo» e «Inicio».
  - Tarjeta de batería: «Hoy, ≈ X % de batería», más « · ahorro inteligente activo» si `lowBatteryPause` o `masterScreenOffOnly` están activos. X viene de la Tarea 18; hasta entonces, 0.
  - Avisos (*toast*): «Cambiado con doble toque», «Activa «Doble toque» para cambiar así» y ««{nombre}» rota ahora en {bloqueo|inicio}».
  - Barras de estado:

    | Estado | Texto |
    |---|---|
    | `NotActive` | «Paper Cliff no es tu fondo ahora» + botón «Activar», que abre `LiveWallpaper.chooserIntent` (Tarea 14). Se decide con `LiveWallpaper.isActive(context)` al abrir y en cada `ON_RESUME`; no depende de que el motor esté conectado. |
    | `NoItems` | «"{nombre}" se quedó sin fotos» |
    | `BatteryPaused` | «En pausa por batería baja» |
    | `PendingScreenOff` | etiqueta «Al apagar la pantalla» en lugar de la cuenta atrás |
  - Sin carruseles: la tarjeta grande es un recuadro discontinuo con «Crea tu primer carrusel», que lleva a `Route.Create()`.
- **Miniaturas:** las ediciones se aplican con `ColorFilter.colorMatrix(composeForCompose(...))`, más `Modifier.blur` en API 31+, y escala y origen con `graphicsLayer`. Cambian con un fundido de 1,1 s.
- Un toque en la tarjeta grande abre `Route.Preview` tras 280 ms. Un doble toque llama a `heroDoubleTap()`.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class HomeViewModelTest {
    @Test fun demo_matchesPrototype() { val s = vmWith(DemoState).state.value; assertEquals("07:42", s.countdown); assertEquals("04 / 12", s.heroPos); assertEquals("Cada 10 min · aleatorio", s.rhythmLine); assertEquals("12 fondos · cada 10 min · aleatorio", s.carouselMeta); assertEquals(MediaKey("demo:1049"), s.hero); assertEquals(MediaKey("demo:16"), s.next) }
    @Test fun pause_freezesCountdown() { /* togglePause; avanzar el reloj 60 s */ assertEquals("07:42", s.countdown); assertEquals(LiveState.PAUSED, s.live); assertEquals("En pausa", s.countdownLabel) }
    @Test fun pendingScreenOff_label() { /* vencido, con «Esperar» activado */ assertEquals(Banner.PendingScreenOff, s.banner) }
    @Test fun pickCarousel_assignsCurrentTarget_andToasts() { vm.setTarget(HOME); vm.pickCarousel(ciudad); assertEquals(CarouselRef(ciudad), assignments[HOME]); assertEquals("«Ciudad» rota ahora en inicio", toasts.first()) }
    @Test fun heroDoubleTap_disabled_hints() { /* doubleTap desactivado */ assertEquals("Activa «Doble toque» para cambiar así", toasts.first()) }
    @Test fun noItems_showsReason() { /* carrusel sin fotos */ assertEquals(Banner.NoItems("Costa al amanecer"), s.banner) }
    @Test fun notActive_showsBanner() { /* comprobación de fondo activo falsa → false; vm.onResume() */ assertEquals(Banner.NotActive, s.banner) }
}
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w412dp-h892dp-xhdpi")
class HomeScreenshotTest {
    @Test fun inicio_bloqueo_claro() = matches("inicio-bloqueo-claro") { HomeScreen(demoUi(target = LOCK)) }
    // y lo mismo para inicio-bloqueo-oscuro, inicio-inicio-claro e inicio-inicio-oscuro
}
```

  `demoUi` usa `EngineStatus(active = true)`, para que no salga la barra de aviso.
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.home.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** `HomeViewModel`, combinando los *flows* de los repositorios, el estado del motor y un reloj de 1 s, y `HomeScreen`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 11 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Inicio: fondo actual, cola, cuenta atrás, disparadores y carruseles"`

### Task 16: Crear y editar carrusel

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/ui/create/{CreateScreen.kt, CreateViewModel.kt, Step1Photos.kt, Step2Rhythm.kt, Step3Target.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/ui/create/{CreateViewModelTest.kt, CreateScreenshotTest.kt}`

**Interfaces:**
- Consumes: `MediaRepository` y `Album` (Tarea 9), `CarouselRepository` (Tarea 8), `EngineHub.reload()` (Tarea 12), formatos y modelo (Tarea 4) y componentes (Tarea 13).
- Produces:
  - `data class CreateUi(val step: Int, val editing: Boolean, val kicker: String, val title: String, val sub: String, val albums: List<Album>, val album: AlbumRef?, val wholeAlbum: Boolean, val grid: List<MediaKey>, val selection: List<MediaKey>, val rhythm: Rhythm, val target: Target, val name: String, val blurOnHome: Boolean, val summary: String, val footNote: String, val nextLabel: String, val nextEnabled: Boolean, val homeCarouselName: String?)`
  - `class CreateViewModel(editId: Long?, preselected: List<MediaKey>, ...)` con:
    - `val ui: StateFlow<CreateUi>`
    - `fun pickAlbum(ref: AlbumRef)`, `fun toggleWholeAlbum()`, `fun toggle(m: MediaKey)`
    - `fun setInterval(min: Int)`, `fun setOrder(o: Order)`, `fun setTransition(t: Transition)`, `fun toggleTrigger(t: TriggerKind)`
    - `fun setTarget(t: Target)`, `fun setName(n: String)`, `fun toggleBlurOnHome()`
    - `fun next()`, `fun back()`, `fun delete()`
    - `val done: Flow<String>`: el texto del aviso al terminar.
  - Usa `TriggerKind` (Tarea 4).
  - `val partialNotice: String?`: «Paper Cliff solo ve las fotos que elegiste. Puedes darle acceso a todas en Ajustes.» si `MediaRepository.access()` es PARTIAL; si no, `null`. Se muestra encima de la cuadrícula del paso 1.
- **Reglas del prototipo:**
  - Paso 1 con «Usar todo el álbum» activado: la selección es el álbum entero. Tocar una foto apaga el interruptor y deja todas menos esa.
  - Con 0 fotos seleccionadas no se puede seguir.
  - Al editar, se empieza en el paso 2 y el encabezado es «Editar · {nombre}».
  - Nombre por defecto: el del álbum si se usa entero; si no, «Nuevo carrusel».
  - Al terminar: `save` + `assign(target)` + `engineHub.reload()`, y aviso ««{nombre}» aplicado · primer cambio en {intervalLabel}». Al editar: ««{nombre}» actualizado».
- **Textos** de los pasos, las filas de disparadores y los destinos: los del prototipo.
- **«Eliminar»** (nuevo): solo al editar, un icono `delete` en la barra superior con el diálogo «¿Eliminar «{nombre}»?» y las opciones «Eliminar» / «Cancelar».

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class CreateViewModelTest {
    @Test fun selection_numbersInTapOrder() { vm.toggle(k3); vm.toggle(k1); assertEquals(listOf(k3, k1), vm.ui.value.selection) }
    @Test fun wholeAlbum_thenTap_keepsRest() { vm.pickAlbum(viajes); vm.toggleWholeAlbum(); vm.toggle(k2); assertFalse(vm.ui.value.wholeAlbum); assertEquals(albumItems - k2, vm.ui.value.selection) }
    @Test fun next_disabledWithZero() { assertFalse(vm.ui.value.nextEnabled) }
    @Test fun texts_step2() { goTo(2); assertEquals("Ritmo", vm.ui.value.title); assertEquals("Cada 10 min", vm.ui.value.footNote) }
    @Test fun summary_step3() { select(8); goTo(3); assertEquals("8 fondos · cada 10 min · aleatorio", vm.ui.value.summary); assertEquals("Crear y aplicar", vm.ui.value.nextLabel) }
    @Test fun defaults_matchSpec() { assertEquals(Rhythm(), vm.ui.value.rhythm); assertEquals(Target.DISTINCT, vm.ui.value.target) }
    @Test fun defaultName() { vm.pickAlbum(viajes); vm.toggleWholeAlbum(); assertEquals("Viajes", vm.ui.value.name); /* sin álbum entero */ assertEquals("Nuevo carrusel", other.ui.value.name) }
    @Test fun finish_new_toast() = runTest { select(3); goTo(3); vm.setName("Viajes 2026"); vm.next(); assertEquals("«Viajes 2026» aplicado · primer cambio en 10 min", vm.done.first()) }
    @Test fun edit_startsAtStep2_andToastsUpdated() = runTest { val e = editVm(existing); assertEquals(2, e.ui.value.step); assertEquals("Editar · Costa al amanecer", e.ui.value.kicker); goTo(3, e); e.next(); assertEquals("«Costa al amanecer» actualizado", e.done.first()) }
}
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w412dp-h892dp-xhdpi")
class CreateScreenshotTest { /* crear-1, crear-2 y crear-3 en claro y oscuro, con el estado del prototipo: álbum Viajes y 8 seleccionadas */ }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.create.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** el ViewModel y los tres pasos con la disposición del prototipo y los cambios (d) y (e) de la Tarea 3.
  - Presets: 1, 5, 10, 15, 30, 60, 360 y 1440, con el número grande de `intervalBig`.
  - Los contadores de los álbumes usan `thousandsEs`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 15 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Crear y editar carrusel en tres pasos"`

### Task 17: Vista previa, Aplicar e importar desde otras apps

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/ui/preview/{PreviewScreen.kt, PreviewViewModel.kt, GlPreviewView.kt, LockMock.kt, HomeMock.kt, ToolSheet.kt, ApplySheet.kt}`
- Create: `app/src/main/kotlin/com/papercliff/app/share/{ImportActivity.kt, ImportCopier.kt}`
- Modify: `AndroidManifest.xml` (`ImportActivity` exportada con `SEND` y `SEND_MULTIPLE` para `image/*`)
- Test: `app/src/test/kotlin/com/papercliff/app/ui/preview/{PreviewViewModelTest.kt, PreviewScreenshotTest.kt}`, `app/src/test/kotlin/com/papercliff/app/share/ImportCopierTest.kt`

**Interfaces:**
- Consumes: `WallpaperRenderer`, `EglCore` y `RenderFrame` (Tarea 10); `visibleSourceRect` y `gaussianBlur` (Tarea 7); `CarouselRepository.applyMedia` y `EditRepository` (Tarea 8); `EngineHub.reload()` (Tarea 12); formatos (Tarea 4).
- Produces:
  - `enum class PreviewTool(val label: String, val icon: String) { FRAME("Encuadre","crop"), FILTERS("Filtros","photo_filter"), BLUR("Desenfoque","blur_on") }`
  - `enum class ApplyTarget(val label: String, val icon: String) { LOCK("Pantalla de bloqueo","lock"), HOME("Pantalla de inicio","home"), BOTH("Ambas pantallas","phone_android") }`
  - `data class PreviewUi(val media: MediaKey, val mode: Screen, val tool: PreviewTool, val edit: Edit, val sheetOpen: Boolean, val applyOpen: Boolean, val applyTarget: ApplyTarget, val keep: Boolean, val keepEnabled: Boolean, val keepLabel: String, val frameHint: String)`
  - `class PreviewViewModel(media: MediaKey, ...)` con:
    - `val ui: StateFlow<PreviewUi>`
    - `fun setMode(s: Screen)`, `fun setTool(t: PreviewTool)`, `fun setZoom(p: Int)`, `fun pan(dxFraction: Float, dyFraction: Float)`
    - `fun setFilter(f: FilterName)`, `fun setBlur(px: Int)`, `fun setDim(pct: Int)`
    - `fun toggleSheet()`, `fun openApply()`, `fun setApplyTarget(t: ApplyTarget)`, `fun toggleKeep()`
    - `suspend fun apply(): String`: devuelve el aviso.
  - `data class PreviewSpec(val media: MediaKey, val edit: Edit)`
  - `val LocalPreviewSurface: ProvidableCompositionLocal<@Composable (PreviewSpec, Modifier) -> Unit>`: en la app, `GlPreviewView` (un `TextureView` con su propio hilo y `WallpaperRenderer`); en las pruebas, una `Image` con `ColorMatrix`.
  - `class ImportCopier(context: Context) { suspend fun copy(uris: List<Uri>, resolver: ContentResolver): List<MediaKey> }`: copia cada imagen a `filesDir/imported/<uuid>.<ext>` y devuelve `MediaKey("file://…")`; ignora lo que no sea `image/*`.
- **Reglas:**
  - Al abrir se carga la edición guardada de esa foto. Es una decisión propia: el prototipo la reiniciaba siempre.
  - Herramienta por defecto: «Filtros». Pista de encuadre: «Amplía y arrastra la imagen para encuadrar.» con zoom 100, y «Arrastra la imagen para encuadrar.» por encima de 100.
  - El desplazamiento se limita a [0,100] y equivale a `100 / anchoVista × 1,6` por píxel, como `pvMove`.
  - `keepLabel` = «Añadir también a «{nombre del carrusel de inicio si el destino es HOME; si no, el del bloqueo}»». Se desactiva (`keepEnabled = false`) si ese carrusel usa el álbum entero o si no hay carrusel.
  - `apply()` guarda la edición **con el atenuado**, llama a `applyMedia(media, pantallas, keep)` y a `engineHub.reload()`, y devuelve «Aplicado en {bloqueo e inicio | la pantalla de bloqueo | la pantalla de inicio} y añadido al carrusel» o «… hasta el próximo cambio».
  - La maqueta del bloqueo usa `lockDateLong(hoy)` y `clockLabel(ahora)`. La del inicio lleva la tarjeta de cristal con «PAPER CLIFF», el nombre del carrusel, «Siguiente fondo en» y la cuenta atrás, más 8 iconos y el *dock* si la hoja está plegada.
- **ImportActivity:** no tiene interfaz. Copia las imágenes y abre `MainActivity` con `EXTRA_IMPORTED: ArrayList<String>` (las claves). `MainActivity`, en `onCreate` y `onNewIntent`, va a `Route.Preview(media, Route.Home)` si hay una sola y a `Route.Create(preselected = …)` si hay varias.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class PreviewViewModelTest {
    @Test fun defaults() { assertEquals(PreviewTool.FILTERS, vm.ui.value.tool); assertEquals("Amplía y arrastra la imagen para encuadrar.", vm.ui.value.frameHint) }
    @Test fun loadsSavedEdit() { /* edición guardada NOCHE, 8 px */ assertEquals(FilterName.NOCHE, vm.ui.value.edit.filter) }
    @Test fun pan_isClamped() { vm.setZoom(150); vm.pan(-5f, 0f); assertEquals(100f, vm.ui.value.edit.panX) }
    @Test fun apply_both_keep() = runTest { assertEquals("Aplicado en bloqueo e inicio y añadido al carrusel", vm.apply()) }
    @Test fun apply_lock_temp() = runTest { vm.setApplyTarget(ApplyTarget.LOCK); vm.toggleKeep(); assertEquals("Aplicado en la pantalla de bloqueo hasta el próximo cambio", vm.apply()) }
    @Test fun apply_savesDim() = runTest { vm.setDim(30); vm.apply(); assertEquals(30, edits.get(media).dimPct) }
    @Test fun keep_disabledForWholeAlbumCarousel() { /* bloqueo con un carrusel de álbum entero */ assertFalse(vm.ui.value.keepEnabled) }
}
@RunWith(AndroidJUnit4::class)
class ImportCopierTest {
    @Test fun copiesImage() = runTest { val out = copier.copy(listOf(fakeImageUri), resolver); assertTrue(File(URI(out.single().value)).exists()) }
    @Test fun ignoresNonImage() = runTest { assertTrue(copier.copy(listOf(fakePdfUri), resolver).isEmpty()) }
}
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w412dp-h892dp-xhdpi")
class PreviewScreenshotTest { /* vista-previa-bloqueo, vista-previa-inicio y aplicar, en claro y oscuro, con demo:1045 */ }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.preview.*" --tests "com.papercliff.app.share.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** el ViewModel, la pantalla con la hoja de herramientas y la de Aplicar, `GlPreviewView`, `ImportCopier` e `ImportActivity`. La disposición es la del prototipo con el cambio (f) de la Tarea 3.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 15 pruebas superadas.
- [ ] **Paso 5: comprobar a mano en el emulador.**
  - El filtro «Noche» con atenuado del 30 % se ve igual en la vista previa que como fondo tras aplicarlo.
  - Compartir una imagen desde Archivos abre la vista previa.
- [ ] **Paso 6: commit.** `git commit -m "Vista previa con edición, Aplicar e importar desde otras apps"`

### Task 18: Ajustes, batería estimada y créditos

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/battery/{UsageMeter.kt, BatteryModel.kt}`
- Create: `app/src/main/kotlin/com/papercliff/app/ui/settings/{SettingsScreen.kt, SettingsViewModel.kt, BatteryCard.kt, CreditsScreen.kt}`
- Modify: `PaperCliffWallpaperService.kt` (llama a `usageMeter.sample()` en cada suceso y a `onChange()` en cada `Advance`) y `HomeViewModel.kt` (la línea de batería usa `BatteryModel`)
- Test: `app/src/test/kotlin/com/papercliff/app/battery/{BatteryModelTest.kt, UsageMeterTest.kt}`, `app/src/test/kotlin/com/papercliff/app/ui/settings/{SettingsViewModelTest.kt, SettingsScreenshotTest.kt}`

**Interfaces:**
- Consumes: `usage_hour` y `SettingsRepository` (Tarea 8), `EngineHub` (Tarea 12), `LiveWallpaper` y `MediaPermissions` (Tareas 14 y 9), y componentes (Tarea 13).
- Produces:
  - `object BatteryModel { const val K_PCT_PER_CPU_SECOND: Double; const val P_PCT_PER_SCREEN_MINUTE: Double; fun estimatePct(cpuMs: Long): Double; fun screenMinutes(pct: Double): Int }`
    - Las constantes son los valores `k` y `p` de `docs/superpowers/fase0-resultados.md` §8, copiados con 4 cifras significativas.
    - Si la §8 aún no los tiene, se usan `K = 0.0012` (≈1 J por segundo de CPU sobre una batería de unos 23 Wh) y `P = 0.15` (el prototipo equipara 0,6 % a 4 min de pantalla). Van con el comentario `// PROVISIONAL: sustituir por fase0-resultados §8` y una línea `Ruling:` en el registro de ejecución.
  - `class UsageMeter(dao: UsageDao, clock: Clock, cpu: () -> Long = Process::getElapsedCpuTime, procStart: () -> Long = Process::getStartElapsedRealtime) { suspend fun sample(); suspend fun onChange(); fun last24h(): Flow<List<HourUsage>> }`
    - La diferencia de CPU se suma a la hora en curso. Si cambió `procStart`, la diferencia es el valor actual de CPU.
  - `data class HourUsage(val hourStart: Long, val cpuMs: Long, val changes: Int)`
  - `data class Bar(val heightDp: Int, val current: Boolean)`
  - `data class PermStatus(val label: String, val value: String, val granted: Boolean)`
  - `data class SettingsUi(val dayPct: String, val screenLine: String, val bars: List<Bar>, val hourLabels: List<String>, val lowOn: Boolean, val lowDesc: String, val threshold: Int, val screenOffOnly: Boolean, val lockMode: LockScreenMode, val lockModeDesc: String, val doubleTap: Boolean, val theme: ThemeMode, val perms: List<PermStatus>, val widgetCarousel: String, val widgetImage: MediaKey?, val countdown: String)`
  - `class SettingsViewModel(...) { val ui: StateFlow<SettingsUi>; fun toggleLowBattery(); fun setThreshold(p: Int); fun toggleScreenOffOnly(); fun setLockMode(m: LockScreenMode); fun toggleDoubleTap(); fun setTheme(t: ThemeMode); fun addWidget(); fun addTile() }`
- **Textos:**
  - Del prototipo: «Batería · 24 h», «Ahorro activo», «de la batería del día.», «Como N min de pantalla.», «Pausar con batería baja», «Por debajo del 20 %» / «El carrusel sigue con cualquier nivel», «Cambiar solo con la pantalla apagada», «Accesos rápidos», «Widget 4 × 2», «Añadir al inicio», «Mosaico de Ajustes rápidos», «Añadir», «Doble toque para cambiar», «Apariencia», «Tema», «Permisos» y «PAPER CLIFF 1.0 · ANDROID 10+».
  - Nuevos:

    | Dónde | Texto |
    |---|---|
    | Sección | «Pantalla de bloqueo» |
    | Ayuda de Automática | «Paper Cliff elige según tu teléfono» |
    | Ayuda de Animada | «El bloqueo se ve con transiciones, como el inicio» |
    | Ayuda de Foto fija | «Más compatible: una foto que cambia al apagar la pantalla» |
    | Fila | «Créditos y licencias» |
    | Debajo de «Doble toque para cambiar» | «Si tu teléfono bloquea la pantalla con doble toque, se harán las dos cosas.» (Fase 0: en HyperOS pasa con «Doble toque para bloquear» activado) |
- **Barras:** 24, de la hora siguiente a la actual de ayer hasta la actual.
  - Altura `6 + v×5` dp, con `v = round(9 × pct/max)` y un mínimo de 1 si es mayor que 0.
  - La actual en `acc` y el resto en `barIdle`.
  - Etiquetas: cada 6 horas desde la primera, y «Ahora».
- **Al cambiar el modo de bloqueo:** se guarda en `settings.lockScreenMode` y se llama a `engineHub.reload()`. Si pasa a ANIMATED a mano, `StaticLockWriter.clear()`.
- **Widget y mosaico:**
  - `addWidget()` usa `AppWidgetManager.requestPinAppWidget`; si no se puede, muestra el aviso «Mantén pulsado el inicio y elige Widgets › Paper Cliff».
  - `addTile()` usa `StatusBarManager.requestAddTileService` en API 33+ y luego avisa «Cambiar fondo» añadido a Ajustes rápidos. Por debajo de API 33 avisa «Abre Ajustes rápidos, pulsa editar y arrastra «Cambiar fondo»».
- **Créditos:** Space Grotesk y JetBrains Mono (SIL Open Font License 1.1), Material Symbols (Apache License 2.0), y AndroidX, Kotlin y Coil (Apache License 2.0). Cada fila abre su texto desde `assets/licencias/`.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class BatteryModelTest {
    @Test fun estimate_usesK() { assertEquals(2.0 * BatteryModel.K_PCT_PER_CPU_SECOND, BatteryModel.estimatePct(2000), 1e-12) }
    @Test fun screenMinutes() { assertEquals(4, BatteryModel.screenMinutes(4 * BatteryModel.P_PCT_PER_SCREEN_MINUTE)) }
}
class UsageMeterTest {
    @Test fun delta_addedToCurrentHour() = runTest { cpu = 1000; meter.sample(); cpu = 1500; meter.sample(); assertEquals(500, hours().last().cpuMs) }
    @Test fun processRestart_countsFromZero() = runTest { cpu = 9000; meter.sample(); procStart = 77; cpu = 300; meter.sample(); assertEquals(300, hours().last().cpuMs) }
    @Test fun changes_counted() = runTest { meter.onChange(); meter.onChange(); assertEquals(2, hours().last().changes) }
}
class SettingsViewModelTest {
    @Test fun lowBatteryDesc() { assertEquals("Por debajo del 20 %", vm.ui.value.lowDesc); vm.toggleLowBattery(); assertEquals("El carrusel sigue con cualquier nivel", vm.ui.value.lowDesc) }
    @Test fun lockMode_persistsAndReloadsEngine() = runTest { vm.setLockMode(LockScreenMode.STATIC); assertEquals(LockScreenMode.STATIC, settings.first().lockScreenMode); assertEquals(1, hub.reloads) }
    @Test fun theme_persists() = runTest { vm.setTheme(ThemeMode.DARK); assertEquals(ThemeMode.DARK, settings.first().themeMode) }
}
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "w412dp-h892dp-xhdpi")
class SettingsScreenshotTest { /* ajustes en claro y oscuro, con las barras de demostración del prototipo [5,6,4,3,5,7,6,8,9,7,5,3,2,1,1,1,1,1,2,4,6,7,8,5] y 0,6 % */ }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.battery.*" --tests "com.papercliff.app.ui.settings.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** todo lo de esta tarea con la disposición del prototipo y el cambio (g) de la Tarea 3.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 10 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Ajustes, estimación de batería y créditos"`

### Task 19: Widget, mosaico y avisos

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/widget/{NextChangeWidget.kt, WidgetUpdater.kt, SkipReceiver.kt}`, `app/src/main/res/layout/widget_next_change.xml`, `app/src/main/res/xml/widget_next_change_info.xml`, `app/src/main/res/drawable/{ic_skip_next.xml, ic_autorenew.xml, ic_notification.xml, widget_scrim.xml}`
- Create: `app/src/main/kotlin/com/papercliff/app/tile/ChangeWallpaperTileService.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/notify/{Alerts.kt, WallpaperCheckWorker.kt}`
- Modify: `AndroidManifest.xml` (receptor del widget, `SkipReceiver` no exportado y `TileService` con `BIND_QUICK_SETTINGS_TILE`) y `PaperCliffWallpaperService.kt` (llama a `WidgetUpdater` en cada cambio; encola `WallpaperCheckWorker` al destruir el último motor que no es de vista previa; lanza los avisos de batería y de carrusel sin fotos)
- Test: `app/src/test/kotlin/com/papercliff/app/widget/WidgetUpdaterTest.kt`, `app/src/test/kotlin/com/papercliff/app/tile/ChangeWallpaperTileServiceTest.kt`, `app/src/test/kotlin/com/papercliff/app/notify/{AlertsTest.kt, WallpaperCheckWorkerTest.kt}`

**Interfaces:**
- Consumes: `EngineHub.skip()` (Tarea 12), `CarouselRepository` (Tarea 8), `LiveWallpaper.isActive` (Tarea 14), `BitmapLoader` (Tarea 12) y `countdownLabel` (Tarea 4).
- Produces:
  - `object WidgetUpdater { fun build(context: Context, carouselName: String, image: Bitmap?, remainingMs: Long, active: Boolean): RemoteViews; fun updateAll(context: Context) }`
    - Usa el `Chronometer` en cuenta atrás, con `base = elapsedRealtime + remainingMs`.
    - Sin el fondo activo, el texto es «Activa Paper Cliff como fondo» y al tocarlo se abre la app.
    - Los id de `widget_next_change.xml` son `widget_image`, `widget_title` («PAPER CLIFF» o el aviso de activar), `widget_carousel`, `widget_label`, `widget_countdown` y `widget_skip`.
  - Al tocar el aviso «dejó de ser tu fondo» se abre directamente `LiveWallpaper.chooserIntent`. Los otros dos avisos abren la app.
  - `object Alerts { const val CHANNEL = "avisos"; fun ensureChannel(c: Context); fun notActive(c: Context); fun batteryPaused(c: Context, threshold: Int); fun noItems(c: Context, name: String) }`
    - El canal se llama «Avisos» y tiene `IMPORTANCE_LOW`.
  - `class WallpaperCheckWorker : CoroutineWorker`: si `!LiveWallpaper.isActive` y `onboardingDone`, llama a `Alerts.notActive`.
- **Textos de los avisos** (nuevos):

  | Aviso | Título | Texto |
  |---|---|---|
  | El fondo dejó de ser Paper Cliff | «Paper Cliff dejó de ser tu fondo» | «Toca para activarlo otra vez.» |
  | Pausa por batería | «Carrusel en pausa por batería baja» | «Vuelve a cambiar al cargar o al pasar del {n} %.» |
  | Carrusel sin fotos | «"{nombre}" se quedó sin fotos» | «Revisa el álbum o el permiso de fotos.» |
- **Widget:**
  - Tamaño mínimo de 250×110 dp, `targetCellWidth = 4` y `targetCellHeight = 2`; esquinas de 26 dp en API 31+.
  - Usa las letras del sistema, porque `RemoteViews` no acepta fuentes propias: «PAPER CLIFF» en monoespaciada de 10,5 sp, el nombre del carrusel a 12 sp, «Siguiente fondo en» a 13 sp, la cuenta atrás a 44 sp y el botón blanco redondo de 52 dp con `ic_skip_next`.
- **Mosaico:** etiqueta «Cambiar fondo», subtítulo con el nombre del carrusel del bloqueo (API 29+) y al tocarlo `engineHub.skip()`. Si Paper Cliff no es el fondo activo, el subtítulo es «Activa Paper Cliff» y al tocarlo se abre la app con `startActivityAndCollapse`.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
@RunWith(AndroidJUnit4::class)
class WidgetUpdaterTest {
    @Test fun build_showsNameAndCountdown() { val v = WidgetUpdater.build(ctx, "Costa al amanecer", null, 462_000, active = true).apply(ctx, FrameLayout(ctx)); assertEquals("Costa al amanecer", v.findViewById<TextView>(R.id.widget_carousel).text); assertTrue(v.findViewById<Chronometer>(R.id.widget_countdown).isCountDown) }
    @Test fun inactive_showsActivate() { val v = WidgetUpdater.build(ctx, "", null, 0, active = false).apply(ctx, FrameLayout(ctx)); assertEquals("Activa Paper Cliff como fondo", v.findViewById<TextView>(R.id.widget_title).text) }
}
@RunWith(AndroidJUnit4::class) class ChangeWallpaperTileServiceTest { @Test fun click_skipsBoth() { /* EngineHub falso */ tile.onClick(); assertEquals(setOf(LOCK, HOME), hub.lastSkip) } }
@RunWith(AndroidJUnit4::class) class AlertsTest { @Test fun channel_isLowImportance() { Alerts.ensureChannel(ctx); assertEquals(IMPORTANCE_LOW, nm.getNotificationChannel("avisos").importance) } }
@RunWith(AndroidJUnit4::class) class WallpaperCheckWorkerTest { @Test fun notActive_postsNotification() = runTest { /* isActive = false, onboardingDone = true */ TestListenableWorkerBuilder<WallpaperCheckWorker>(ctx).build().doWork(); assertEquals("Paper Cliff dejó de ser tu fondo", shadowOf(nm).allNotifications.single().extras.getString(EXTRA_TITLE)) } }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.widget.*" --tests "com.papercliff.app.tile.*" --tests "com.papercliff.app.notify.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** todo lo de esta tarea con las firmas y textos de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 5 pruebas superadas.
- [ ] **Paso 5: comprobar a mano en el emulador.**
  - El widget anclado desde Ajustes muestra la cuenta atrás.
  - Saltar desde el widget y desde el mosaico cambia el fondo.
  - Poner otro fondo en el sistema avisa en menos de 2 minutos.
- [ ] **Paso 6: commit.** `git commit -m "Widget, mosaico de Ajustes rápidos y avisos"`

### Task 20: APK firmada y verificación en el POCO

**Files:**
- Modify: `app/build.gradle.kts`
  - Añade `signingConfigs.release`, que lee `storeFile`, `storePassword`, `keyAlias` y `keyPassword` de un archivo cuya ruta viene en la propiedad de Gradle `papercliff.keystoreProperties`. El archivo está **fuera** del repositorio, por ejemplo en `%USERPROFILE%\.config\papercliff\firma.properties`.
  - Si falta la propiedad, `assembleRelease` falla con el mensaje «Falta papercliff.keystoreProperties».
- Create: `docs/superpowers/fase1-verificacion.md`

**Interfaces:**
- Consumes: toda la Fase 1.

- [ ] **Paso 1: crear la clave de firma** fuera del repositorio.
  - Run: `keytool -genkeypair -v -keystore "$HOME/.config/papercliff/papercliff-release.jks" -alias papercliff -keyalg RSA -keysize 4096 -validity 36500`. Después se escribe `firma.properties` junto al `.jks`.
  - Se avisa al usuario de que guarde una copia del `.jks` y de las contraseñas: sin ellas no podrá actualizar la app instalada.
- [ ] **Paso 2: ejecutar todas las pruebas.**
  - Run: `./gradlew :app:testDebugUnitTest` y, con el emulador encendido, `./gradlew :app:connectedDebugAndroidTest`.
  - Expected: `BUILD SUCCESSFUL` en las dos, sin pruebas fallidas.
- [ ] **Paso 3: compilar la versión firmada.**
  - Run: `./gradlew :app:assembleRelease -Ppapercliff.keystoreProperties="$HOME/.config/papercliff/firma.properties"`
  - Expected: `app/build/outputs/apk/release/app-release.apk`.
- [ ] **Paso 4: instalar en el POCO.**
  - Run: `adb install -r app/build/outputs/apk/release/app-release.apk`
  - Expected: `Success`.
- [ ] **Paso 5: verificación con el usuario.** Se marca cada punto en `docs/superpowers/fase1-verificacion.md`:
  1. Bienvenida → permisos → «Activar» abre el selector y, al volver, aparece «Listo».
  2. Crear un carrusel con «Cámara» entero, cada 1 min, «Uno distinto en cada una».
  3. El bloqueo y el inicio muestran carruseles distintos. El cambio ocurre al apagar la pantalla («Esperar» activado).
  4. Al desbloquear cambia el inicio con fundido (solo si pasó 1 min).
  5. El doble toque en un hueco del inicio cambia el fondo.
  6. El cargador cambia el fondo si el disparador está activo.
  7. La vista previa con filtro, desenfoque y atenuado queda igual como fondo.
  8. «Solo hasta el próximo cambio» vuelve al carrusel tras el siguiente cambio.
  9. Compartir una foto desde la galería abre la vista previa.
  10. Ajustes: el umbral de batería, el modo de bloqueo, el tema y los créditos funcionan.
  11. Widget y mosaico.
  12. Borrar una foto del carrusel desde la galería: el carrusel sigue sin pantallas negras (Review Focus 1).
  13. Poner otro fondo: llega el aviso (Review Focus 5).
  14. El icono provisional, para revisarlo con el usuario.
- [ ] **Paso 6: commit.** `git add app/build.gradle.kts docs/superpowers/fase1-verificacion.md && git commit -m "Fase 1: versión firmada y verificación en el POCO"`
