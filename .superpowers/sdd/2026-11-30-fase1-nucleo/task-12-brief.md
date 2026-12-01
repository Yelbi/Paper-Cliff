### Task 12: El fondo animado (servicio del sistema)

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/engine/{PaperCliffWallpaperService.kt, EngineHub.kt, FrameSource.kt, BitmapLoader.kt, BlurCache.kt, StaticLockWriter.kt, RenderLoop.kt}`, `app/src/main/res/xml/paper_cliff_wallpaper.xml`, `app/src/main/res/drawable/wallpaper_thumb.xml`
- Create: `app/src/debug/kotlin/com/papercliff/app/debug/DebugSeedReceiver.kt` y `app/src/debug/AndroidManifest.xml`. Es solo para la compilación de depuración: crea un carrusel con las `n` fotos más recientes, sin pasar por la interfaz.
- Modify: `AndroidManifest.xml` (el servicio con `BIND_WALLPAPER`, el `intent-filter` y `meta-data`; `SET_WALLPAPER`) y `AppGraph.kt` (añade `engineHub`)
- Test: `app/src/test/kotlin/com/papercliff/app/engine/{EngineHubTest.kt, FrameSourceTest.kt}`, `app/src/androidTest/kotlin/com/papercliff/app/engine/BitmapLoaderTest.kt`

**Interfaces:**
- Consumes: `EngineController`, `DoubleTapDetector` y `LockPlacement` (Tarea 11); `WallpaperRenderer`, `EglCore` y `RenderFrame` (Tarea 10); `CarouselRepository`, `EditRepository` y `SettingsRepository` (Tarea 8); `visibleSourceRect`, `gaussianBlur` y `blurSigmaPx` (Tarea 7); `FilterName.steps()` (Tarea 6).
- Produces:
  - `enum class EngineProblem { NO_ITEMS, NO_PERMISSION }`
  - `data class EngineStatus(val active: Boolean, val paused: Boolean, val batteryPaused: Boolean, val pending: Set<Screen>, val lockMode: LockMode, val problem: EngineProblem?)`
  - `interface EngineListener { fun onSkip(screens: Set<Screen>); fun onReload() }`
  - `class EngineHub { val status: StateFlow<EngineStatus>; fun skip(screens: Set<Screen> = setOf(Screen.LOCK, Screen.HOME)); fun reload(); internal fun attach(l: EngineListener); internal fun detach(l: EngineListener); internal fun publish(s: EngineStatus) }`
  - `fun interface ImageSource { suspend fun load(m: MediaKey, w: Int, h: Int): Bitmap? }`
  - `class BitmapLoader(context: Context) : ImageSource`: usa `ImageDecoder` con `setTargetSampleSize` o `setTargetSize`, de modo que el lado corto de la imagen quede ≥ que el de la superficie y nunca más del doble. Devuelve `null` con `FileNotFoundException` o `SecurityException`.
  - `class BlurCache`: `fun blurred(m: MediaKey, src: Bitmap, sigmaPx: Float): Bitmap`. Trabaja a 1/4 de tamaño con `sigma/4` y guarda en LRU los 2 últimos.
  - `class StaticLockWriter(context: Context) { fun write(b: Bitmap): Boolean; fun clear(): Boolean }`: `setBitmap(…, FLAG_LOCK)` y `clear(FLAG_LOCK)`, ambos dentro de `try/catch(Throwable)`.
  - `data class LoadedFrame(val media: MediaKey, val frame: RenderFrame)`
  - `class FrameSource(repo: CarouselRepository, edits: EditRepository, images: ImageSource, blur: BlurCache)`. No necesita superficie, así que se prueba sin el motor:
    - `suspend fun current(screen: Screen, w: Int, h: Int, homeBlur: Boolean): LoadedFrame?`: si una foto no carga, llama a `repo.dropMissing`, vuelve a intentarlo con la siguiente y, si no queda ninguna, devuelve `null`.
    - `suspend fun preloadNext(screen: Screen, w: Int, h: Int)`: deja preparada la siguiente (`Rotation.upcoming(…, 1)`). En memoria solo se guardan la actual y la siguiente de cada pantalla.
  - `class PaperCliffWallpaperService : WallpaperService`, con el motor interno `PaperCliffEngine`, que usa `FrameSource`.
- **Comportamiento del motor:**
  - Registra un receptor dinámico de `SCREEN_ON`, `SCREEN_OFF`, `USER_PRESENT` y `POWER_CONNECTED`, y lee `ACTION_BATTERY_CHANGED`.
    - En API 33+ se registra con `Context.RECEIVER_EXPORTED`, porque con `NOT_EXPORTED` no llega `USER_PRESENT`, que lo envía SystemUI (Fase 0). El receptor va en el servicio, no en cada motor, para no recibir cada suceso dos veces cuando hay vista previa.
    - `onCommand("android.wallpaper.keyguardgoingaway")` cuenta como `UserPresent`. Llega ≈1 s antes que el `USER_PRESENT` real, que se ignora si aparece en los 3 s siguientes. Así la transición coincide con la animación de desbloqueo.
    - `onCommand("android.wallpaper.tap")` también alimenta el `DoubleTapDetector`, igual que `onTouchEvent`. Si llegan los dos para un mismo toque (con menos de 50 ms de diferencia), cuenta como uno.
  - Pasa cada suceso a `EngineController.handle` y ejecuta sus acciones:
    - `Advance` → `repo.advance` y renderizado con transición.
    - `ScheduleTick` → `Handler.postAtTime`.
    - `NotifyColors` → `notifyColorsChanged()`.
    - `WriteStaticLock` → `StaticLockWriter`.
    - `ResetClock` → `repo.resetClock`.
  - **`LockMode`:** `LockPlacement.resolve(settings.lockScreenMode, SDK_INT, wallpaperFlags (API 34+), WallpaperManager.getWallpaperId(FLAG_LOCK))`. Se recalcula al crear el motor, al hacerse visible y en `onWallpaperFlagsChanged`.
  - **Qué carrusel dibuja:**
    - Con `LockMode.STATIC`: siempre el del inicio. El bloqueo lo lleva el plan B.
    - Con ANIMATED en API 34+: si `getWallpaperFlags()` es solo `FLAG_LOCK` o solo `FLAG_SYSTEM`, eso decide.
    - Con ANIMATED, si tiene los dos o en versiones anteriores: decide `isKeyguardLocked`, con el bloqueo activo `LOCK` y si no `HOME`.
    - En el inicio, si el carrusel tiene `blurOnHome`, dibuja la versión desenfocada con `blurSigmaPx(12, w)`.
  - **Carga:** los fotogramas salen de `FrameSource.current`. Con 0 fotos → `problem = NO_ITEMS` y se dibuja un fondo liso `bg`.
  - Después de cada cambio, y al apagarse la pantalla, se llama a `FrameSource.preloadNext`. En `onSurfaceChanged` se vuelve a cargar al nuevo tamaño, porque la pantalla puede girar o cambiar en tabletas y plegables.
  - `onComputeColors` devuelve `WallpaperColors.fromBitmap` del fondo actual, a escala de 64 px.
  - Los motores con `isPreview` dibujan pero no cambian el estado.
  - Escribe en logcat con la etiqueta `PaperCliff`: `motor visible=<b> bloqueo=<b>`, `cambio carrusel=<id> item=<clave> animado=<b>` y `planB escrito=<b>`.
- **XML del fondo:** `android:settingsActivity="com.papercliff.app.MainActivity"`, la descripción «Fondos que cambian solos» y la miniatura.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class EngineHubTest {
    @Test fun skip_reachesAttachedListener() { val hub = EngineHub(); var got: Set<Screen>? = null; hub.attach(object : EngineListener { override fun onSkip(s: Set<Screen>) { got = s }; override fun onReload() {} }); hub.skip(); assertEquals(setOf(LOCK, HOME), got) }
    @Test fun noEngine_statusInactive() { assertFalse(EngineHub().status.value.active) }
}
@RunWith(AndroidJUnit4::class)
class FrameSourceTest {
    @Test fun loadFailure_dropsAndShowsNext() = runTest { /* ImageSource falso que da null para m2; actual = m2 */ val f = source.current(LOCK, 100, 200, false); assertEquals(MediaKey("m3"), f!!.media); assertFalse(MediaKey("m2") in repo.get(id)!!.items) }
    @Test fun allMissing_isNull() = runTest { /* ImageSource que siempre da null */ assertNull(source.current(LOCK, 100, 200, false)) }
}
```

  La prueba instrumentada `BitmapLoaderTest.huge_isDecodedAtTargetSize` genera un JPEG de 8000×6000 en `cacheDir`, lo carga para 1220×2712 y comprueba que el lado corto está entre 1220 y 2440. `missing_isNull` comprueba que un URI inexistente da `null`.
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.EngineHubTest" --tests "com.papercliff.app.engine.FrameSourceTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** todo lo de esta tarea con las firmas y el comportamiento de arriba.
  - `DebugSeedReceiver` acepta `--ei n`, `--ei interval` y `--ez wait`. Crea el carrusel «Prueba» con destino BOTH y llama a `engineHub.reload()`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2 y `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.papercliff.app.engine.BitmapLoaderTest`.
  - Expected: 4 pruebas JVM y 2 instrumentadas superadas.
- [ ] **Paso 5: comprobar a mano en el emulador.**
  - Preparar los datos:
    - Copiar 3 fotos al emulador con `adb push foto1.jpg foto2.jpg foto3.jpg /sdcard/Pictures/` y avisar a la galería con `adb shell content call --uri content://media/external/file --method scan_volume --arg external_primary`.
    - Conceder el permiso de fotos con `adb shell pm grant com.papercliff.app android.permission.READ_MEDIA_IMAGES`.
    - Crear el carrusel con `adb shell am broadcast -n com.papercliff.app/.debug.DebugSeedReceiver --ei n 3 --ei interval 1 --ez wait false`.
    - Run: `adb shell am start -a android.service.wallpaper.CHANGE_LIVE_WALLPAPER --ecn android.service.wallpaper.extra.LIVE_WALLPAPER_COMPONENT com.papercliff.app/.engine.PaperCliffWallpaperService` y establecer el fondo.
    - Expected (`adb logcat -s PaperCliff`): `motor visible=true bloqueo=false` y, al minuto, `cambio … animado=true`.
  - Con «Esperar» activado: el cambio llega con `animado=false` tras `adb shell input keyevent 26`.
- [ ] **Paso 6: commit.** `git commit -m "Fondo animado: motor, carga de fotos, plan B del bloqueo y puente con la app"`

