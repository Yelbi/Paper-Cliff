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

