### Task 3: Prototipo de referencia de la Fase 1, capturas y comparador

**Files:**
- Create: `design/fase1-referencia.dc.html` (copia de `design/Paper Cliff.dc.html` con los cambios del paso 1)
- Create: `tools/referencia/package.json` (dependencia `playwright`), `tools/referencia/capturas.mjs`
- Create: `design/referencia/capturas/*.png` (generadas)
- Create: `app/src/test/kotlin/com/papercliff/app/testing/ReferenceCompare.kt`
- Test: `app/src/test/kotlin/com/papercliff/app/testing/ReferenceCompareTest.kt`

**Interfaces:**
- Produces:
  - `object ReferenceCompare { fun diffRatio(actual: BufferedImage, expected: BufferedImage, channelTolerance: Int = 32, radius: Int = 2, ignoreTopPx: Int = 72, ignoreBottomPx: Int = 24): Double; fun assertMatches(actual: File, expected: File, maxDiffRatio: Double = 0.04, diffOut: File) }`
  - Un píxel cuenta como distinto si **ningún** píxel a `radius` de distancia en la otra imagen está dentro de `channelTolerance` en los cuatro canales.
  - Capturas `design/referencia/capturas/<estado>-<claro|oscuro>.png` a 824×1784 (412×892 a escala 2).

- [ ] **Paso 1: crear `design/fase1-referencia.dc.html`** con estos cambios y ninguno más:
  - (a) **Permisos:** la fila «Segundo plano» pasa a título «Fondo animado», con el texto «Para cambiar el fondo a tiempo, aunque la app esté cerrada.» y el botón «Activar»; al concederse, «Listo». Se quita la fila opcional «Ubicación aproximada».
  - (b) **«¿Por dónde empezamos?»:** solo queda «Con mis fotos».
  - (c) **Inicio:** se quita la sección «Hoy». La tarjeta de batería dice «Hoy, **≈ 0,6 %** de batería · ahorro inteligente activo».
  - (d) **Crear, paso 1:** se oculta el selector «Mis fotos / Galería / Videos».
  - (e) **Crear, paso 3:** se quita la fila «Profundidad en el bloqueo».
  - (f) **Vista previa:** las herramientas son Encuadre, Filtros y Desenfoque (fuera la capa y el interruptor de profundidad). La herramienta por defecto es «Filtros».
  - (g) **Ajustes:**
    - Se quitan «Videos en pausa con Ahorro de batería», «Calidad de video» y «Descargar solo con Wi-Fi».
    - «0,6 %» pasa a «≈ 0,6 %».
    - Antes de «Apariencia», una sección «Pantalla de bloqueo» con un selector «Automática / Animada / Foto fija» (Automática marcada) y el texto «Paper Cliff elige según tu teléfono».
    - En Permisos: «Fotos y videos», «Fondo animado» (Activo) y «Notificaciones».
    - Antes del pie, una fila «Créditos y licencias» con `chevron_right`.
  - (h) `VIDEO = []`: sin insignias «VIVO» ni movimiento.
- [ ] **Paso 2: escribir `tools/referencia/capturas.mjs`** con Playwright:
  - Chromium a 1280×1000 con `deviceScaleFactor: 2` y `colorScheme` claro u oscuro.
  - `page.clock.install({ time: new Date('2026-11-27T09:41:00') })` y luego `pauseAt`, para que no se mueva nada.
  - Captura del elemento de 412×892 de la pantalla del teléfono.
  - Estados, navegando con clics como haría una persona:

    | Estado | Pantalla |
    |---|---|
    | `bienvenida` | |
    | `permisos` | ninguno concedido |
    | `primer-paso` | |
    | `inicio-bloqueo` | |
    | `inicio-inicio` | |
    | `crear-1` | |
    | `crear-2` | |
    | `crear-3` | |
    | `vista-previa-bloqueo` | id 1045, Filtros |
    | `vista-previa-inicio` | |
    | `aplicar` | |
    | `ajustes` | |
  - Run: `cd tools/referencia && npm install && npx playwright install chromium && node capturas.mjs`
  - Expected: 24 PNG en `design/referencia/capturas/`.
- [ ] **Paso 3: escribir las pruebas del comparador, que fallan.**

```kotlin
class ReferenceCompareTest {
    private fun img(w: Int, h: Int, fill: Int) = BufferedImage(w, h, TYPE_INT_ARGB).apply { for (x in 0 until w) for (y in 0 until h) setRGB(x, y, fill) }
    @Test fun identical_isZero() { assertEquals(0.0, ReferenceCompare.diffRatio(img(100, 200, -1), img(100, 200, -1), ignoreTopPx = 0, ignoreBottomPx = 0), 0.0) }
    @Test fun block_counts() {
        val a = img(100, 200, -1); val b = img(100, 200, -1); for (x in 40 until 50) for (y in 90 until 100) b.setRGB(x, y, 0xFF000000.toInt())
        assertEquals(100.0 / 20000, ReferenceCompare.diffRatio(a, b, ignoreTopPx = 0, ignoreBottomPx = 0), 1e-9)
    }
    @Test fun onePixelShift_isTolerated() { /* línea negra de 1 px en x=50 frente a x=51 */ assertEquals(0.0, /* … */ 0.0, 0.0) }
    @Test(expected = IllegalArgumentException::class) fun sizeMismatch_throws() { ReferenceCompare.diffRatio(img(10, 10, -1), img(10, 11, -1)) }
}
```

- [ ] **Paso 4: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.testing.ReferenceCompareTest"`
  - Expected: no compila.
- [ ] **Paso 5: implementar `ReferenceCompare`.**
  - `assertMatches` escribe la imagen de diferencias en `diffOut`: los píxeles distintos en magenta sobre la referencia aclarada.
  - Falla con `"<archivo>: <ratio> > <max>"`.
- [ ] **Paso 6: ejecutar y ver que pasan.**
  - Run: el comando del paso 4.
  - Expected: 4 pruebas superadas.
- [ ] **Paso 7: commit.** `git add design tools app/src/test && git commit -m "Referencias del prototipo para la Fase 1 y comparador de capturas"`

