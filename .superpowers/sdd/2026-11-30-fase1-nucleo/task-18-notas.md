# Tarea 18: notas del controlador

Completan el brief (`task-18-brief.md`) y son tan obligatorias como él. Los cambios de diseño están en `cambios-tarea3.md`, sobre todo el (g).

1. **`k` y `p` ya están medidos** (`docs/superpowers/fase0-resultados.md`, §8): `K_PCT_PER_CPU_SECOND = 0.0009168` y `P_PCT_PER_SCREEN_MINUTE = 0.2091`. No van ni el comentario `PROVISIONAL` ni la línea `Ruling:`, solo un comentario de una línea con la fuente.

2. **`UsageMeter`**
   - Una sola instancia por proceso, en `AppGraph`: `val usage by lazy { UsageMeter(db.usage(), SystemClockSource) }`. `UsageDao.add(hourStart, cpuMs, changes)` ya suma a la fila o la crea.
   - La hora es la hora **local** en curso (`ZoneId.systemDefault()`, truncada a la hora), porque las etiquetas de las barras son horas del reloj del usuario.
   - El último valor de CPU y `procStart` viven en memoria. Actualízalos antes de la primera suspensión, o usa un `Mutex`: dos motores pueden llamar a `sample()` a la vez y el mismo tramo no puede sumarse dos veces.

3. **En el motor** (`PaperCliffWallpaperService.kt`):
   - `sample()` va en `send(e)`, después de `process(e)`, y `onChange()` en `advance(a)`.
   - Las dos llamadas van dentro de `guarded(…)`, porque un fallo de la base de datos no puede parar el motor (patrón de `serial` y `guarded`, líneas 281-305).

4. **Una sola cifra de batería**
   - El porcentaje es la suma de `estimatePct` de las 24 horas de `last24h()`.
   - Ajustes y la línea de Inicio enseñan la misma cifra con el mismo formato: `"≈ " + percentEs(pct)` (cambio (g)). Hoy `HomeViewModel` no pasa `batteryPct` a `buildHomeUi` y sale siempre 0: pásale esa suma.
   - `screenLine` = «Como N min de pantalla.», con `N = screenMinutes(pct)`.
   - «Ahorro activo» sale con la misma condición que en Inicio (`lowBatteryPause || masterScreenOffOnly`, `HomeUiState.kt:135`).

5. **Barras**
   - Las horas sin fila cuentan 0. Si el máximo es 0, todas miden 6 dp.
   - La última (la hora actual) va en `acc` y las demás en el `light-dark(#C9C8C2,#45464C)` del prototipo de referencia (`barIdle`, si ya está en el tema).

6. **Los ajustes que lee el motor lo recargan.** El motor solo lee los ajustes en `loadConfig()` (`PaperCliffWallpaperService.kt:421`). Por eso `toggleLowBattery`, `setThreshold`, `toggleScreenOffOnly`, `toggleDoubleTap` y `setLockMode` guardan y después llaman a `engineHub.reload()`. El tema no lo necesita (`PaperCliffRoot` ya lo aplica).

7. **ANIMATED a mano** → `StaticLockWriter.clear()` en `Dispatchers.IO`. Si falla, se anota y la app sigue. Pásalo al ViewModel como función, para poder probarlo.

8. **Permisos** (cambio (g) y `permStatus` de `design/fase1-referencia.dc.html`)
   - «Fotos y videos» → «Permitido», «Fondo animado» → «Activo», «Notificaciones» → «Permitidas». Si falta, «Permitir» en `accInk`.
   - Notificaciones: `NotificationManagerCompat.areNotificationsEnabled()` (vale para todas las API). Fotos: lo que ya hay en `MediaPermissions`. Fondo: `LiveWallpaper.isActive`.
   - Al tocar «Permitir», fotos y notificaciones abren `ACTION_APPLICATION_DETAILS_SETTINGS` de la app, y «Fondo animado» abre `LiveWallpaper.chooserIntent`. (Ruling del controlador: el prototipo abría un diálogo propio; ir a la pantalla del sistema también funciona tras una negativa permanente.)
   - El estado se vuelve a leer al volver a la app (`ON_RESUME`).

9. **Widget y mosaico** (las clases las crea la Tarea 19)
   - Usa `ComponentName(context, "com.papercliff.app.widget.NextChangeWidget")` y `ComponentName(context, "com.papercliff.app.tile.ChangeWallpaperTileService")` como texto, con el comentario «la clase llega en la Tarea 19».
   - Hasta entonces fallan, así que el fallo tiene que llevar al aviso de respaldo:
     - `requestPinAppWidget` que devuelve `false` o lanza → «Mantén pulsado el inicio y elige Widgets › Paper Cliff».
     - `requestAddTileService` con un código de error → el aviso de API < 33.
   - Si va bien (añadido o ya estaba): ««Cambiar fondo» añadido a Ajustes rápidos», como `addTile` del prototipo de referencia.
   - La maqueta del widget (`widgetCarousel`, `widgetImage`, `countdown`) muestra el carrusel del **bloqueo**, igual que la tarjeta del inicio de la vista previa (`PreviewMock`, `ui/preview/PreviewViewModel.kt`). Reutiliza ese cálculo (sácalo a una función compartida si hace falta) y `everySecond()` de Inicio para la cuenta atrás. No lo dupliques.

10. **Créditos**
    - `Route.Credits` ya existe.
    - Space Grotesk → `licencias/space-grotesk-OFL.txt`; JetBrains Mono → `licencias/jetbrains-mono-OFL.txt`; Material Symbols, AndroidX, Kotlin y Coil → `licencias/material-symbols-APACHE-2.0.txt` (comprueba que es el texto de Apache 2.0 y no lo copies).
    - El texto se lee en `Dispatchers.IO`. Atrás cierra el texto antes de salir de Créditos, y desde Créditos vuelve a Ajustes.

11. **Márgenes, avisos y accesibilidad**
    - Ajustes es una pestaña: el contenido acaba por encima de la barra inferior y los avisos salen donde los pone `ToastHost` para las pestañas (como en Inicio).
    - En cada fila con interruptor, la zona táctil es la fila entera (`Modifier.toggleable(role = Role.Switch)`), y TalkBack lee la etiqueta con el estado.
    - Los chips de umbral usan `PcChip`, que ya tiene la zona de 48 dp. La altura de `Segmented` es un minor diferido de la Tarea 13: no la cambies aquí.

12. **Capturas**
    - Las referencias ya existen: `design/referencia/capturas/ajustes-{claro,oscuro}.png`. Salen de `design/fase1-referencia.dc.html`, que ya tiene el cambio (g).
    - Mismo `ScreenshotRule`, con `@GraphicsMode(NATIVE)` y `w412dp-h892dp-xhdpi`, y el umbral de 0,04 **sin tocar**: si no pasa, se arregla la pantalla.
    - Las barras de la prueba son las del prototipo (valores `v` de 0 a 9, la última como actual) y «≈ 0,6 %».

13. **Solo el emulador**
    - `ANDROID_SERIAL=emulator-5554` en Gradle y `adb -s emulator-5554`. El POCO está conectado ahora mismo: no le mandes nada.
    - Comprobación a mano:
      - abrir Ajustes;
      - cambiar el modo de bloqueo y ver la recarga del motor en logcat;
      - tocar «Añadir» del widget y del mosaico (hasta la Tarea 19 sale el aviso de respaldo);
      - abrir un texto de Créditos y volver con Atrás.
