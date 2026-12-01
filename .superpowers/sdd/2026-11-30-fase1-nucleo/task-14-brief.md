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

