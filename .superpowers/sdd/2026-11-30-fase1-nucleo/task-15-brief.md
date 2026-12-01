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

