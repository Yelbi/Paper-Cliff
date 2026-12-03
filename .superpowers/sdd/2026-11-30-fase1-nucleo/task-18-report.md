# Tarea 18: informe

## Implementado
- `battery/BatteryModel.kt` (k=0.0009168, p=0.2091 de la §8; `estimatePct`, `screenMinutes`, `dayPct`) y `battery/UsageMeter.kt` (`HourUsage`, `sample()` con `Mutex`, `onChange()`, `last24h()` que se renueva al cambiar de hora; hora local en curso).
- `AppGraph.usage` (una instancia). Motor: `sample()` en `send(e)` tras `process(e)` y `onChange()` en `advance(a)`, ambos dentro de `guarded`.
- Una sola cifra de batería: `HomeViewModel` recibe `batteryPct: Flow<Double>` (por defecto 0) y `HomeRoute` le pasa `last24h().map(dayPct)`; Ajustes usa la misma suma y el mismo formato `"≈ " + percentEs`.
- `ui/settings/`: `SettingsViewModel` (+ `SettingsSystem` / `AndroidSettingsSystem`), `SettingsScreen`, `BatteryCard`, `CreditsScreen`. Rutas Settings y Credits en `PaperCliffRoot`.
- Los ajustes del motor (`toggleLowBattery`, `setThreshold`, `toggleScreenOffOnly`, `toggleDoubleTap`, `setLockMode`) guardan y llaman a `engineHub.reload()`; ANIMATED a mano llama a `clearStaticLock` en IO antes del reload. El tema no recarga.
- Permisos: se leen en `Dispatchers.Default` y se repiten en `ON_RESUME`; «Permitir» abre ajustes de la app (fotos, notificaciones) o `LiveWallpaper.chooserIntent` (fondo animado).
- Widget/mosaico: `ComponentName` por texto (clases de la Tarea 19); fallos acaban en los avisos de respaldo. La maqueta del widget reutiliza `mockCountdown` (extraída de `PreviewViewModel.mockAt`).
- Créditos: seis filas que abren su texto de `assets/licencias/` (leído en IO); Atrás cierra el texto y luego sale a Ajustes. El texto de Apache 2.0 comprobado (201 líneas, texto estándar).

## Pruebas
- `BatteryModelTest` 3, `UsageMeterTest` 5, `SettingsViewModelTest` 10, `SettingsScreenshotTest` 2: 20 nuevas, todas en verde. Suite JVM completa: 204 pruebas, 0 fallos (184 + 20).
- Capturas (umbral 0,04 sin tocar): `ajustes-claro` 0,0226; `ajustes-oscuro` 0,0224.
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.battery.*" --tests "com.papercliff.app.ui.settings.*"` con `app/src/main` guardado aparte: `e: BatteryModelTest.kt:7:53 Unresolved reference 'BatteryModel'` (no compila, como pide el brief).
- GREEN: mismo comando con el código: BUILD SUCCESSFUL.

## Comprobación manual (emulador-5554, el POCO no se tocó)
- Ajustes abre con la barra de abajo y el contenido desplazable hasta «PAPER CLIFF 1.0 · ANDROID 10+».
- Modo de bloqueo: Animada y Foto fija se marcan y persisten. No se ve la recarga del motor en logcat porque `onReload` no escribe ningún log; la recarga se cubre en `SettingsViewModelTest` (listener contado).
- «Añadir al inicio» muestra «Mantén pulsado el inicio y elige Widgets › Paper Cliff»; «Añadir» del mosaico muestra «Abre Ajustes rápidos, pulsa editar y arrastra «Cambiar fondo»» (las clases llegan en la Tarea 19).
- Créditos: se abre el texto de Coil (Apache 2.0); Atrás cierra el texto, Atrás de nuevo vuelve a Ajustes.
- Batería real: «≈ 0,0 %» con 24 barras planas y la última en azul (el medidor empieza a contar ahora).

## Archivos
Nuevos: `battery/{BatteryModel,UsageMeter}.kt`, `ui/settings/{SettingsScreen,SettingsViewModel,BatteryCard,CreditsScreen}.kt` y las 4 pruebas. Modificados: `AppGraph.kt`, `PaperCliffWallpaperService.kt`, `PaperCliffRoot.kt`, `HomeViewModel.kt`, `HomeScreen.kt` (solo la fábrica), `PreviewViewModel.kt` (`mockCountdown`), `PcChip.kt`, `strings.xml`.

## Interpretaciones y notas
- `SettingsUi` lleva dos campos más que el brief: `saver` (Ahorro activo, misma condición que Inicio) y `dayPct` ya es String; `saver` es el añadido.
- `PcChip` gana `modifier` y `stretch` (compatibles hacia atrás) para los 4 chips de igual ancho.
- La captura exige que «Como 4 min de pantalla.» parta en tres líneas; Chrome mide la cifra ~4 dp más ancha, así que el texto lleva `end = 3.dp` (comentado).
- `UsageMeter`: la primera muestra de un proceso solo fija la referencia (lo exigen las pruebas del brief), así que la CPU anterior a ella no se cuenta.
- Al volver de Créditos se pierde la posición de scroll de Ajustes (`key(route)` recrea la composición).
- `SettingsViewModel.kt` (~230 líneas) incluye `AndroidSettingsSystem`; se podría mover a un archivo propio.
- `progress.md` aparece modificado en el árbol pero no es mío y no se incluye en el commit.
