# Tarea 19: informe

## Implementado
- Widget `NextChangeWidget` + `WidgetUpdater` (build/remainingMs/updateAll/refresh) + `SkipReceiver` (no exportado, PendingIntent inmutable), layout, info XML, drawables.
- Mosaico `ChangeWallpaperTileService` (PendingIntent en API 34+, Intent debajo; STATE_ACTIVE/INACTIVE; subtítulo con el carrusel del bloqueo).
- `Alerts` (canal «avisos» LOW, id fijo por aviso, comprobación de areNotificationsEnabled, sin excepciones) y `WallpaperCheckWorker` (REPLACE, 60 s).
- Motor: `updateWidget()` tras Advance, onReload y Tick; avisos al entrar en BatteryPaused y NO_ITEMS (solo motores reales); worker al destruir el último motor real.
- `mockRemainingSec` extraído de `mockCountdown` (reutilizado por el widget). Ajustes usa `NextChangeWidget::class.java` y `ChangeWallpaperTileService::class.java`.

## Pruebas
- RED: `./gradlew :app:testDebugUnitTest --tests widget.* tile.* notify.*` -> no compila (Unresolved reference 'Alerts', 'WallpaperCheckWorker', ...).
- GREEN: 12/12 de la tarea. Suite JVM completa: 216 pruebas, 0 fallos.
- Hallazgo: RemoteViews no admite `View` simple (InflateException): el velo es un ImageView.

## Emulador (emulator-5554, API 36)
- «Añadir al inicio» muestra el diálogo del sistema; el widget anclado cuenta atrás (capturas en t19-fotos/02-04).
- Botón del widget: logcat `cambio carrusel=1 item=...media/23 animado=true`. Mosaico (añadido con `cmd statusbar add-tile`): subtítulo «Prueba», clic cambia (item 22).
- Sin `TransactionTooLargeException` ni AndroidRuntime en logcat.
- Fondo estático puesto con ATTACH_DATA: el widget pasa a «Activa Paper Cliff como fondo» y en <2 min `dumpsys notification` muestra id=1 canal `avisos` importance=2 (LOW).
- No probado en el emulador: avisos de batería y sin fotos (cubiertos solo por AlertsTest en texto/id), botón «Añadir» del mosaico del diálogo (se usó cmd statusbar).

## Notas
- `build` lleva un parámetro extra `running = true` (cuenta parada).
- Parado, el texto se fija con setTextViewText para que no derive.
- API < 31: foto del widget sin esquinas redondeadas (comentado en el layout).
- Foto del widget sin edición (filtro, atenuado).

## Ronda de arreglos 1
- **I1:** `build` fija todo en las dos ramas: foto (null la borra), título («PAPER CLIFF» al activo) y `VISIBLE` en carrusel, etiqueta, cuenta atrás y botón. Prueba nueva `inactiveThenActive_restoresEverything` (build inactivo, `reapply` con el activo).
- **I2:** el worker llama a `WidgetUpdater.refresh` antes de avisar, y el `onDestroy` del último motor real llama a `updateAll`.
- **I3:** selección extraída a `WidgetUpdater.countdown(...)` (puro) con 5 pruebas (normal, pendiente, pausa, batería, inactivo) y `stopped_showsFixedText` (texto «00:05» fijo).
- **G4:** `updateWidget()` solo marca `widgetDirty`; `serial` llama a `flushWidget()` justo después de `publish()`, así el widget lee el estado ya publicado. Sin prueba unitaria del orden (depende del motor real, que no se prueba en JVM).
- **Hallazgo propio en el emulador:** al volver a aplicar Paper Cliff el widget seguía en «Activa…» porque nada lo refrescaba al arrancar el motor. Añadido `updateWidget()` en `onCreate` del motor (no vista previa).
- Pruebas: `./gradlew :app:testDebugUnitTest --tests widget.* tile.* notify.*` -> 18/18 (Widget 10, Alerts 4, Worker 2, Tile 2); suite JVM completa: 222 pruebas, 0 fallos.
- Emulador (solo emulator-5554, capturas 23-29 en t19-fotos): activo -> inactivo (fondo estático con Fotos): los dos widgets pasan a «Activa Paper Cliff como fondo» (27). Inactivo -> activo (Activar en la app, «pantalla de inicio y bloqueo»): vuelven título, «Prueba», cuenta atrás (41:52), botón y foto (29). Sin AndroidRuntime.
