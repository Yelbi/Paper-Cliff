# Tarea 19: notas del controlador

Completan el brief (`task-19-brief.md`) y son tan obligatorias como él.

1. **Lo que dejó la Tarea 18**
   - Ajustes ya pide el widget y el mosaico por nombre de clase (`ui/settings/SettingsViewModel.kt:227` y `:237`; ruling de la T18). Crea las clases con esos nombres exactos.
   - Cambia esos dos textos por `NextChangeWidget::class.java` y `ChangeWallpaperTileService::class.java`.
   - En el emulador (API 36), «Añadir» del widget y del mosaico ya no deben dar el aviso de respaldo, sino el diálogo del sistema.

2. **Qué enseña el widget**
   - El carrusel del **bloqueo**, como la maqueta de Ajustes y la tarjeta de inicio de la vista previa: nombre, foto actual y tiempo hasta el siguiente cambio.
   - El tiempo ya se calcula en `mockCountdown` (`ui/preview/PreviewViewModel.kt:195`). Reutiliza esa lógica en vez de copiarla: `WidgetUpdater.build` recibe milisegundos, así que puede hacer falta separar el «cuánto falta» del texto.
   - El `Chronometer` nunca enseña negativos. Va parado (`started = false`) en el tiempo que quede, o en 0:00, en tres casos:
     - el cambio espera a que se apague la pantalla («Esperar»);
     - el carrusel está en pausa;
     - está en pausa por batería (`engineHub.status.value.batteryPaused`).
   - El motor llama a `WidgetUpdater.updateAll` después de:
     - cada `Advance`;
     - cada `onReload`, que cubre la pausa, la edición de carruseles y los ajustes;
     - cada `Tick`, que cubre el momento en que el cambio queda pendiente.
   - Siempre dentro de `guarded(…)` y sin decodificar en el hilo principal.

3. **La foto del widget cruza un binder** (≈1 MB por transacción, compartido). Decodifícala con `BitmapLoader` a 512 px como mucho en el lado largo (≈0,5 MB en ARGB_8888). En el emulador, comprueba en logcat que no sale `TransactionTooLargeException`.

4. **`SkipReceiver`**
   - No exportado, con un `PendingIntent` explícito e inmutable (`FLAG_IMMUTABLE`).
   - Llama a `graph().engineHub.skip()`.
   - El botón lleva la `contentDescription` «Cambiar fondo».

5. **Mosaico**
   - En API 34+, `startActivityAndCollapse(Intent)` lanza `UnsupportedOperationException` con targetSdk 34 o más (aquí, 36). Usa la versión con `PendingIntent` en API 34+ y la de `Intent` por debajo.
   - Estado `STATE_ACTIVE` si Paper Cliff es el fondo y `STATE_INACTIVE` si no.
   - Subtítulo (API 29+): el nombre del carrusel del bloqueo o «Activa Paper Cliff».
   - Se actualiza en `onStartListening`.
   - En el manifiesto:
     - `exported="true"` con `android:permission="android.permission.BIND_QUICK_SETTINGS_TILE"`;
     - la acción `android.service.quicksettings.action.QS_TILE`;
     - icono `ic_autorenew` y etiqueta «Cambiar fondo».

6. **Avisos**
   - Antes de publicar, `NotificationManagerCompat.areNotificationsEnabled()`. Si da falso, no se publica, y nunca debe escaparse una excepción.
   - Un id fijo por tipo de aviso: si llegan dos (dos motores, o el mismo estado otra vez), el segundo sustituye al primero en vez de apilarse.
   - El motor solo avisa al **entrar** en el estado, y solo los motores que no son de vista previa:
     - `BatteryPaused(paused = true)` cuando antes no lo estaba;
     - `NO_ITEMS` cuando aparece el problema (`PaperCliffWallpaperService.kt:372`), con el nombre del carrusel.
   - Icono pequeño `ic_notification` (monocromo) y `setAutoCancel(true)`.
   - «Dejó de ser tu fondo» abre `LiveWallpaper.chooserIntent` como `PendingIntent` de actividad. Los otros dos abren `MainActivity`.
   - Ruling del controlador: el plan escribe `"{nombre}" se quedó sin fotos`. Va con comillas latinas, como el resto de la app: `«%1$s» se quedó sin fotos`. Batería: `%1$d`.

7. **`WallpaperCheckWorker`**
   - Se encola en `onDestroy` del motor cuando ya no queda ninguno que no sea de vista previa, junto a la línea 164 de `PaperCliffWallpaperService.kt`.
   - Con `enqueueUniqueWork("comprobar-fondo", ExistingWorkPolicy.REPLACE, …)` y un retraso inicial de 60 s. Si el motor se destruye porque se vuelve a aplicar Paper Cliff, al comprobar ya está activo y no avisa. El paso 5 del brief pide el aviso en menos de 2 minutos.
   - Lee `onboardingDone` de `graph().settings`. Sin restricciones de red ni de carga.
   - `work-testing` ya está en las dependencias de prueba.

8. **Disposición del widget** (`RemoteViews` solo admite vistas del sistema)
   - Foto con `centerCrop`, el velo `widget_scrim.xml` para que se lea el texto, y textos en blanco.
   - Botón blanco redondo de 52 dp con `ic_skip_next` oscuro.
   - Esquinas de 26 dp con fondo redondeado y `clipToOutline` en API 31+.
   - `widget_next_change_info.xml`: `updatePeriodMillis="0"` (lo actualiza el motor), `previewLayout` en API 31+ y `description`.
   - `NextChangeWidget.onUpdate` llama a `WidgetUpdater.updateAll`, con `goAsync()` si decodifica.
   - La maqueta del widget en Ajustes (`ui/settings/SettingsScreen.kt`) sirve de referencia visual.

9. **Textos nuevos** en `strings.xml`: los del brief, más «PAPER CLIFF», «Siguiente fondo en», «Activa Paper Cliff como fondo», «Cambiar fondo», «Activa Paper Cliff» y «Avisos».

10. **Solo el emulador**
    - `ANDROID_SERIAL=emulator-5554` en Gradle y `adb -s emulator-5554`. El POCO puede seguir conectado: no le mandes nada.
    - Para el paso 5 del brief:
      - antes, `pm grant com.papercliff.app android.permission.POST_NOTIFICATIONS`;
      - el widget se ancla desde Ajustes (el lanzador pide confirmar);
      - el mosaico se añade desde Ajustes o desde la edición de Ajustes rápidos;
      - «otro fondo» es poner un fondo fijo con el selector del sistema y mirar `dumpsys notification` (o la cortina) antes de 2 minutos.
