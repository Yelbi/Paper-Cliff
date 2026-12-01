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

