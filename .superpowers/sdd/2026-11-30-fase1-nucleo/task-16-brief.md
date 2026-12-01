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

