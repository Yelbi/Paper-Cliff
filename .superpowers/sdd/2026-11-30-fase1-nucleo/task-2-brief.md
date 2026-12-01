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

