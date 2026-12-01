# Task 6 - Filtros (informe)
Status: DONE.
Archivos: tools/referencia/filtros.mjs, app/src/test/resources/filtros-chrome.json, app/src/main/kotlin/com/papercliff/app/render/CssFilters.kt, app/src/test/kotlin/com/papercliff/app/render/CssFiltersTest.kt.
Fixture: {"Papel"|"Mono"|"Frío"|"Cálido"|"Noche": {"#RRGGBB": [r,g,b]}}, 5 claves x 12 colores, UTF-8 verificado con iconv.
TDD: RED = `:app:testDebugUnitTest --tests ...CssFiltersTest` -> "Compilation error" (no compila). GREEN = mismo comando -> 4 tests, 0 fallos. Luego `:app:testDebugUnitTest` completo: BUILD SUCCESSFUL.
Diferencia maxima contra Chrome: 0 en todos los canales (reimplementacion en node de las mismas formulas, redondeo a entero). No hizo falta linealizar: Chrome aplica los atajos en sRGB.
Notas: Sepia/Grayscale recortan el monto a [0,1] (como CSS); composeForCompose no recorta entre pasos (aproximacion para miniaturas, sin prueba propia).
Autorevision: sin problemas; la fila alfa es identidad.
