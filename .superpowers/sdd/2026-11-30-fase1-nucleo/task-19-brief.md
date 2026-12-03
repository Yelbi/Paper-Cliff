### Task 19: Widget, mosaico y avisos

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/widget/{NextChangeWidget.kt, WidgetUpdater.kt, SkipReceiver.kt}`, `app/src/main/res/layout/widget_next_change.xml`, `app/src/main/res/xml/widget_next_change_info.xml`, `app/src/main/res/drawable/{ic_skip_next.xml, ic_autorenew.xml, ic_notification.xml, widget_scrim.xml}`
- Create: `app/src/main/kotlin/com/papercliff/app/tile/ChangeWallpaperTileService.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/notify/{Alerts.kt, WallpaperCheckWorker.kt}`
- Modify: `AndroidManifest.xml` (receptor del widget, `SkipReceiver` no exportado y `TileService` con `BIND_QUICK_SETTINGS_TILE`) y `PaperCliffWallpaperService.kt` (llama a `WidgetUpdater` en cada cambio; encola `WallpaperCheckWorker` al destruir el último motor que no es de vista previa; lanza los avisos de batería y de carrusel sin fotos)
- Test: `app/src/test/kotlin/com/papercliff/app/widget/WidgetUpdaterTest.kt`, `app/src/test/kotlin/com/papercliff/app/tile/ChangeWallpaperTileServiceTest.kt`, `app/src/test/kotlin/com/papercliff/app/notify/{AlertsTest.kt, WallpaperCheckWorkerTest.kt}`

**Interfaces:**
- Consumes: `EngineHub.skip()` (Tarea 12), `CarouselRepository` (Tarea 8), `LiveWallpaper.isActive` (Tarea 14), `BitmapLoader` (Tarea 12) y `countdownLabel` (Tarea 4).
- Produces:
  - `object WidgetUpdater { fun build(context: Context, carouselName: String, image: Bitmap?, remainingMs: Long, active: Boolean): RemoteViews; fun updateAll(context: Context) }`
    - Usa el `Chronometer` en cuenta atrás, con `base = elapsedRealtime + remainingMs`.
    - Sin el fondo activo, el texto es «Activa Paper Cliff como fondo» y al tocarlo se abre la app.
    - Los id de `widget_next_change.xml` son `widget_image`, `widget_title` («PAPER CLIFF» o el aviso de activar), `widget_carousel`, `widget_label`, `widget_countdown` y `widget_skip`.
  - Al tocar el aviso «dejó de ser tu fondo» se abre directamente `LiveWallpaper.chooserIntent`. Los otros dos avisos abren la app.
  - `object Alerts { const val CHANNEL = "avisos"; fun ensureChannel(c: Context); fun notActive(c: Context); fun batteryPaused(c: Context, threshold: Int); fun noItems(c: Context, name: String) }`
    - El canal se llama «Avisos» y tiene `IMPORTANCE_LOW`.
  - `class WallpaperCheckWorker : CoroutineWorker`: si `!LiveWallpaper.isActive` y `onboardingDone`, llama a `Alerts.notActive`.
- **Textos de los avisos** (nuevos):

  | Aviso | Título | Texto |
  |---|---|---|
  | El fondo dejó de ser Paper Cliff | «Paper Cliff dejó de ser tu fondo» | «Toca para activarlo otra vez.» |
  | Pausa por batería | «Carrusel en pausa por batería baja» | «Vuelve a cambiar al cargar o al pasar del {n} %.» |
  | Carrusel sin fotos | «"{nombre}" se quedó sin fotos» | «Revisa el álbum o el permiso de fotos.» |
- **Widget:**
  - Tamaño mínimo de 250×110 dp, `targetCellWidth = 4` y `targetCellHeight = 2`; esquinas de 26 dp en API 31+.
  - Usa las letras del sistema, porque `RemoteViews` no acepta fuentes propias: «PAPER CLIFF» en monoespaciada de 10,5 sp, el nombre del carrusel a 12 sp, «Siguiente fondo en» a 13 sp, la cuenta atrás a 44 sp y el botón blanco redondo de 52 dp con `ic_skip_next`.
- **Mosaico:** etiqueta «Cambiar fondo», subtítulo con el nombre del carrusel del bloqueo (API 29+) y al tocarlo `engineHub.skip()`. Si Paper Cliff no es el fondo activo, el subtítulo es «Activa Paper Cliff» y al tocarlo se abre la app con `startActivityAndCollapse`.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
@RunWith(AndroidJUnit4::class)
class WidgetUpdaterTest {
    @Test fun build_showsNameAndCountdown() { val v = WidgetUpdater.build(ctx, "Costa al amanecer", null, 462_000, active = true).apply(ctx, FrameLayout(ctx)); assertEquals("Costa al amanecer", v.findViewById<TextView>(R.id.widget_carousel).text); assertTrue(v.findViewById<Chronometer>(R.id.widget_countdown).isCountDown) }
    @Test fun inactive_showsActivate() { val v = WidgetUpdater.build(ctx, "", null, 0, active = false).apply(ctx, FrameLayout(ctx)); assertEquals("Activa Paper Cliff como fondo", v.findViewById<TextView>(R.id.widget_title).text) }
}
@RunWith(AndroidJUnit4::class) class ChangeWallpaperTileServiceTest { @Test fun click_skipsBoth() { /* EngineHub falso */ tile.onClick(); assertEquals(setOf(LOCK, HOME), hub.lastSkip) } }
@RunWith(AndroidJUnit4::class) class AlertsTest { @Test fun channel_isLowImportance() { Alerts.ensureChannel(ctx); assertEquals(IMPORTANCE_LOW, nm.getNotificationChannel("avisos").importance) } }
@RunWith(AndroidJUnit4::class) class WallpaperCheckWorkerTest { @Test fun notActive_postsNotification() = runTest { /* isActive = false, onboardingDone = true */ TestListenableWorkerBuilder<WallpaperCheckWorker>(ctx).build().doWork(); assertEquals("Paper Cliff dejó de ser tu fondo", shadowOf(nm).allNotifications.single().extras.getString(EXTRA_TITLE)) } }
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.widget.*" --tests "com.papercliff.app.tile.*" --tests "com.papercliff.app.notify.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** todo lo de esta tarea con las firmas y textos de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 5 pruebas superadas.
- [ ] **Paso 5: comprobar a mano en el emulador.**
  - El widget anclado desde Ajustes muestra la cuenta atrás.
  - Saltar desde el widget y desde el mosaico cambia el fondo.
  - Poner otro fondo en el sistema avisa en menos de 2 minutos.
- [ ] **Paso 6: commit.** `git commit -m "Widget, mosaico de Ajustes rápidos y avisos"`

