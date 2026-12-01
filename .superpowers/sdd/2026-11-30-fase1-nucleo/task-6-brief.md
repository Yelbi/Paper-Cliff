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

