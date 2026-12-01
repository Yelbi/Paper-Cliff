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

