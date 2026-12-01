# Tarea 12: lo que dejan las tareas anteriores

Decisiones del controlador y notas de las Tareas 7 a 11 que el brief no puede saber. Si algo choca con el brief, manda esto: está anotado como ruling en el registro.

## Corrige el brief

1. **BitmapLoader y el permiso** (ruling de la Tarea 9). El brief dice «Devuelve `null` con `FileNotFoundException` o `SecurityException`». Queda así:
   - `FileNotFoundException` (archivo borrado) → `null` → `FrameSource` llama a `repo.dropMissing` y prueba con la siguiente.
   - `SecurityException` (permiso retirado) → **no** devuelve `null`: la deja salir. `FrameSource` no borra nada y el motor publica `problem = NO_PERMISSION`.
   - Con un permiso retirado, el motor nunca debe vaciar los carruseles.
   - Ojo: `MediaStoreRepository.items()` y `exists()` también lanzan `SecurityException` sin permiso (Tarea 9).
   - Prueba que lo demuestre en `FrameSourceTest`: un `ImageSource` falso que lanza `SecurityException` → `current` no quita nada del carrusel.

## Renderizador (Tarea 10)

2. **Fotogramas.** Después de `draw`, `swap`. Mientras `draw` devuelva `true` (hay una transición en curso), se pide otro fotograma con `Choreographer`.
3. **Superficie.**
   - En `onSurfaceDestroyed`, `WindowSurface.release()` antes de volver.
   - Las texturas siguen vivas en el contexto: basta con una `WindowSurface` nueva y `makeCurrent`.
   - `renderer.release()` necesita el contexto actual. Si ya no hay superficie, `egl.release()` lo libera todo.
4. **Subida fallida.** `WallpaperRenderer.show` lanza `android.opengl.GLException` si no puede subir la textura (por ejemplo, por falta de memoria) y no cambia nada. Hay que capturarla, anotarla y conservar el fondo actual.
5. **Sin fotos** (`NO_ITEMS`): `draw` deja la pantalla negra. Para el fondo liso `bg` se muestra un bitmap de 1×1 de ese color.
6. **Color.** Decodificar en sRGB (`ImageDecoder.setTargetColorSpace(ColorSpace.get(SRGB))`). El renderizador no gestiona espacios de color: con fotos Display P3 los colores se verían apagados.
7. **Desenfoque.**
   - Lo aplica quien construye el `RenderFrame` (`FrameSource` con `BlurCache`), con `blurSigmaPx(px, anchoSuperficie)`.
   - `gaussianBlur` es O(ancho·alto·radio) y no tiene tope (Tarea 7). `BlurCache` **tiene que** reducir a 1/4 con `sigma/4` antes de llamarlo, como dice el brief.
8. **Cambio de tamaño.** `src` se fija en `show`. Si cambia la proporción de la superficie (al girar, en plegables), hay que volver a llamar a `show` con el `src` recalculado. El brief ya pide recargar en `onSurfaceChanged`.
9. **`EglCore.swap`** anota los fallos y no lanza. Si hace falta distinguir una superficie perdida de `EGL_CONTEXT_LOST` (hay que rehacer el contexto, las texturas y el programa), se puede cambiar para que devuelva el código. Es un minor diferido de la Tarea 10: decide tú si lo necesitas.

## Controlador del motor (Tarea 11)

10. **Al crear el motor**, envía `ScreenOn` o `ScreenOff` según `PowerManager.isInteractive`. El controlador ignora los repetidos.
11. **En `reload()`**, llama a `controller.contentChanged()`, porque la edición o la foto pudo cambiar sin un `Advance`, y después envía `Tick`, que quiere decir «evaluar ahora».
12. **Temporizador.** Cada `handle()` termina con `ScheduleTick(at)` o `CancelTick`. Siempre se quitan los callbacks pendientes y se programa de nuevo.
13. **Orden de las acciones.** Se ejecutan en el orden recibido. `WriteStaticLock` tiene que esperar a que termine el `Advance` anterior, porque escribe la foto actual nueva del bloqueo. `NotifyColors`, igual.
14. **Estado.** `controller.pending` es un `Set<Long>` de ids de carrusel. Para `EngineStatus.pending: Set<Screen>`, cada id se traduce a su pantalla, o a las dos si se comparte.
15. **Doble toque.** `DoubleTapDetector` usa un solo `slopPx` para la distancia entre toques y para el movimiento dentro de un toque. Pásale `ViewConfiguration.get(ctx).scaledDoubleTapSlop`.
16. **Modo del bloqueo.** El controlador ya decide cuándo escribir la foto fija (`WriteStaticLock`): en el primer apagado, cuando está desactualizada y después de un avance del bloqueo. El motor solo ejecuta la acción con `StaticLockWriter`.

## Entorno

17. **Dispositivos.**
    - Pruebas instrumentadas y comprobación a mano, **solo** en el emulador: `ANDROID_SERIAL=emulator-5554` y `adb -s emulator-5554`. Nada en el POCO del usuario.
    - En el emulador sí funcionan `adb shell input tap` y `uiautomator dump`. Sirven para pulsar «Establecer fondo» en el selector que abre `CHANGE_LIVE_WALLPAPER`.
    - Las fotos de prueba se generan en local, en la carpeta de trabajo de la tarea: por ejemplo, 3 degradados de colores distintos con un script pequeño. Luego se suben con `adb push`. No hace falta descargar nada.

## Añadido el 30/11 (revisión previa en la laptop Linux)

18. **`ScheduleTick(atMillis)` está en tiempo de reloj** (`Clock.now()`, milisegundos desde 1970), pero `Handler.postAtTime` usa `SystemClock.uptimeMillis()`. Pasarle `atMillis` tal cual programaría el tick para dentro de décadas y el intervalo nunca vencería con la pantalla a la vista. Hay que usar `postDelayed(r, max(0, atMillis − clock.now()))`, quitando antes los callbacks pendientes (punto 12).
19. **`contentChanged()` solo para recargas que pide la app** (`EngineHub.reload()` desde Crear, Vista previa, Ajustes…). Cuando el motor refresca su `EngineConfig` después de su propio `repo.advance`, **no** debe llamarlo: si no, cada cambio hecho en `ScreenOff` dejaría otro `WriteStaticLock` y otro `NotifyColors` para el apagado siguiente (dos escrituras del bloqueo por cambio en el POCO). Revisión de la Tarea 11, ⚠️ (a).
20. **`EngineStatus.batteryPaused` empieza en `false` al crear el motor.** `BatteryPaused(x)` solo sale cuando cambia y el controlador nuevo parte de `false`; si el `StateFlow` del `EngineHub` (que vive en el proceso) conservara un `true` de un motor anterior, Inicio mostraría «En pausa por batería baja» sin motivo. Revisión de la Tarea 11, ⚠️ (b).
21. **Un `Advance(animate = false)` en `ScreenOn` (R3) se dibuja con `Transition.CUT`** en cuanto termina de cargar, antes de que el usuario vea el inicio. Con el bloqueo ANIMATED es lo que impide ver el cambio. Revisión de la Tarea 11, ⚠️ (c).
