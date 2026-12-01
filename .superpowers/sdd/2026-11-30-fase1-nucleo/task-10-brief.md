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

