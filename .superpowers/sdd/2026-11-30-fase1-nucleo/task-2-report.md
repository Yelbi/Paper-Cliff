# Informe Tarea 2: Colores, tipografías, tema e iconos

Estado: DONE_WITH_CONCERNS (menores)

## Implementado
- `ui/theme/PcColors.kt`, `PcType.kt` (SpaceGrotesk 300-700 con FontVariation.weight, JetBrainsMono 400/500, MonoLabel), `PcTheme.kt` (ThemeMode, LocalPcColors, Pc.colors, PaperCliffTheme), `PcIcon.kt` (dos FontFamily FILL 0/1; opsz 24, wght 300, GRAD 0).
- Prueba `PcThemeTest.kt` (2 pruebas, `createComposeRule` v2).

## Fuentes (res/font) y licencias
- space_grotesk.ttf, 136 676 B: google/fonts `ofl/spacegrotesk/SpaceGrotesk[wght].ttf`.
- jetbrains_mono_regular.ttf 270 224 B y jetbrains_mono_medium.ttf 270 316 B: google/fonts solo trae la variable, así que se tomaron las estáticas del repo oficial JetBrains/JetBrainsMono (`fonts/ttf/JetBrainsMono-{Regular,Medium}.ttf`, OFL).
- material_symbols_rounded.ttf, 11 624 B: subconjunto de Google Fonts css2 con la lista exacta de 37 iconos (sin necesidad del respaldo completo).
- Licencias en `app/src/main/assets/licencias/`: space-grotesk-OFL.txt y jetbrains-mono-OFL.txt (google/fonts), material-symbols-APACHE-2.0.txt (LICENSE de google/material-design-icons).

## TDD
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.theme.PcThemeTest"` -> `Unresolved reference 'LightPcColors' / 'PcIcon'` (compileDebugUnitTestKotlin FAILED), esperado.
- Fallos intermedios: faltaba `import androidx.compose.ui.unit.width` en la prueba; luego el icono medía 9.0.dp porque Robolectric usa gráficos LEGACY (texto simulado, 1 dp por carácter). Se añadió `@GraphicsMode(GraphicsMode.Mode.NATIVE)` a la clase de prueba para medir con la tipografía real.
- GREEN: mismo comando -> BUILD SUCCESSFUL, 2 pruebas superadas. Suite completa `:app:testDebugUnitTest`: 3 pruebas, 0 fallos.

## Autorrevisión / notas
- Con GraphicsMode NATIVE el ancho cae en 22-26 dp, lo que demuestra que la ligadura funciona (con 9 letras sería mucho mayor).
- Concern menor: las tareas futuras que prueben texto/iconos en Robolectric necesitarán también `@GraphicsMode(NATIVE)`. Se podría poner en un `robolectric.properties` global (`graphicsMode=NATIVE`); no se hizo para no tocar las pruebas existentes.
- PcIcon/MonoLabel usan BasicText (sin dependencia de colores de Material), salvo `LocalContentColor` pedido por la firma.
- Commit hecho; sin push.

## Ronda de corrección 1 (F1: sin variante rellena)
- Causa: el TTF recortado era estático (sin `fvar`), así que FILL no variaba.
- Cambios: `material_symbols_rounded.ttf` se volvió a pedir con `@24,300,0,0` (idéntico, 11 624 B, FILL 0 explícito); nuevo `material_symbols_rounded_filled.ttf` (15 080 B, "Material Symbols Rounded Filled Light") pedido con `@24,300,1,0` y la misma lista de 37 iconos. `PcIcon` elige entre `FontFamily(Font(R.font.material_symbols_rounded))` y `..._filled` según `filled`; ya no usa FontVariation. Firma pública igual.
- Prueba nueva `icon_filledDiffersFromOutlined`: dibuja `check_circle` relleno y contorno en una Column, comprueba ancho 22-26 dp en ambos y que `captureToImage()` da píxeles distintos. Nota: con `skip_next` los píxeles salen iguales porque ese glifo es sólido en ambos estilos, así que se usa `check_circle`. Primer intento falló por superponer los dos iconos en el mismo Box (la captura salía igual).
- Comandos: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.theme.PcThemeTest"` -> BUILD SUCCESSFUL; `./gradlew :app:testDebugUnitTest` -> BUILD SUCCESSFUL (4 pruebas, 0 fallos: 1 Smoke + 3 PcThemeTest).
