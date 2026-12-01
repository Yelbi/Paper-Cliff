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

