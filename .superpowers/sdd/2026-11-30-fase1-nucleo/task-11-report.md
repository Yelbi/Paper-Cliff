# Tarea 11: informe del implementador

Estado: **DONE**. Commit `63376cd` «Lógica del motor: cuándo cambiar, disparadores, pausa, colores y plan B» (BASE `9904d8c`). Máquina: laptop Linux.

## Qué implementé

- `engine/EngineModels.kt`: `LockMode`, `ScreenPlan`, `EngineConfig`, `EngineEvent` y `EngineAction`, con las firmas exactas del brief. Los sucesos y acciones sin datos son `data object`.
- `engine/EngineController.kt`: `handle(e, c)`, `pending` (pública solo para leer) y el método nuevo `contentChanged()` (resolución 16). Cada `handle()` sigue estos pasos:
  1. Guarda el estado del suceso (pantalla, visible, bloqueo y última lectura de batería).
  2. Recalcula la pausa por batería, R14 y la «pantalla que se ve».
  3. Aplica la regla propia del suceso: R3, ScreenOff, R5, R6, R7 o R8.
  4. Hace la evaluación general (R1, R2 y R4).
  5. Emite las acciones en el orden de la resolución 17 y acaba siempre con `ScheduleTick` o `CancelTick`.
- `engine/DoubleTapDetector.kt`: sigue la resolución 20 al pie de la letra, con las constantes `MotionEvent.ACTION_*`, que el compilador inserta como enteros.
- `engine/LockPlacement.kt`: ANIMATED y STATIC se respetan tal cual. Con AUTO, en API 34+ y con flags, decide `FLAG_LOCK`; si no, `lockWallpaperId == -1`. Usa `WallpaperManager.FLAG_LOCK`, que también se inserta como entero.

Cómo se reparte cada resolución en el código:

| Resolución | Dónde |
|---|---|
| 1 | `shownScreen` / `shownId` |
| 2 | `distinctBy` por id: un id sale una sola vez y una sola vez avanza |
| 3 | `advancedAt`: último `Advance` emitido; se borra para los planes de R14, que usan `now` |
| 4 y 5 | `due` / `auto`; `advance()` ignora los planes con `itemCount < 2` |
| 6 | `Skip` y `DoubleTap` no miran la pausa |
| 7 | `animate` = el id se ve |
| 8 y 9 | evaluación general solo con la pantalla encendida |
| 10 y 11 | `repeated`; R3 sin el bloqueo STATIC |
| 12 | «momento ScreenOff» = ScreenOff procesado, o un cambio con la pantalla apagada |
| 13 | `UserPresent` pone `keyguard = false` |
| 14 | `BatteryPaused` solo cuando cambia |
| 15 | `staticLock`, `lockRequest`, `staleLock` y `lockKey` |
| 16 | `contentChanged()` |
| 17 a 19 | orden de las acciones, timer de R11 y `pending` recalculado |
| 21 | condiciones de R6 |

## Pruebas: **39** en `com.papercliff.app.engine.*`, todas en verde

- `EngineControllerTest`: **30**. Son las 23 del brief, con sus nombres, más 7 de la resolución 23:
  - `staleConfig_screenOnThenVisible_singleChange` (punto 3)
  - `doubleTap_afterUserPresent_withoutNewVisible` (punto 13)
  - `staticLock_firstScreenOff_writesWithoutDue` (punto 15)
  - `staticLock_skipLock_advancesNow_writesAtScreenOff` (punto 15)
  - `staticLock_unlock_defersToScreenOff_singleAdvance` (punto 15)
  - `contentChanged_writesAndNotifiesAtScreenOff` (punto 16)
  - `doubleTap_whilePaused_advances` (punto 6)
- `DoubleTapDetectorTest`: **4** (las del brief).
- `LockPlacementTest`: **5** (las del brief).
- Suite JVM completa (`./gradlew :app:testDebugUnitTest`): **109 pruebas en 17 suites, 0 fallos, 0 errores y 0 omitidas** (las 70 anteriores más estas 39). `FakeClock` (commit `859662a`) se reutiliza sin cambios.

## TDD

- **RED**:
  - Comando: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.*"`, con `JAVA_HOME` exportado.
  - Resultado: exit 1, con 294 líneas `e:` como `Unresolved reference 'DoubleTapDetector'`, `Unresolved reference 'EngineAction'` y `Unresolved reference 'ScreenPlan'`.
  - Es lo esperado: el paso 2 dice «no compila», porque aún no existían los tipos del motor.
  - Registro: `t11-red.log`.
- **GREEN**:
  - Mismo comando: `BUILD SUCCESSFUL`. Los XML de JUnit dan 30 + 4 + 5 = 39, sin fallos (`t11-green.log`).
  - Después del reinicio lo repetí con `--rerun-tasks`: el mismo resultado.
- **Suite completa**: `./gradlew :app:testDebugUnitTest` → `BUILD SUCCESSFUL`, 109/109. Comprobé que los 17 XML eran de esa ejecución (`t11-all.log`).
- **Mutaciones** (10, una línea cada una; el archivo se restauró después de cada una):
  - Cada una la detecta su prueba:
    - sin `advancedAt` → 4 pruebas, entre ellas `staleConfig_…`
    - sin `advancedAt -= reset` → `clockBackwards_…`
    - sin `keyguard = false` en UserPresent → `doubleTap_afterUserPresent_…` y `unlock_afterMinute_…`
    - sin aplazar el bloqueo STATIC → `staticLock_unlock_…`
    - R15 sin STATIC → `staticLock_visibleWithKeyguard_…`
    - sin R4 → `lockDueWhileOnHome_silent`
    - R3 sin la excepción STATIC → `staticLock_advancesOnlyAtScreenOff_…`
    - doble toque bloqueado en pausa → `doubleTap_whilePaused_…`
    - `contentChanged` sin colores → `contentChanged_…`
  - Sobrevive una, `staleLock = false` al empezar. Es una mutación **equivalente**: `lockKey` empieza en `null`, así que el primer `handle()` siempre marca la foto como desactualizada. Ver la autorrevisión.

## Archivos

- `app/src/main/kotlin/com/papercliff/app/engine/EngineModels.kt` (46 líneas)
- `app/src/main/kotlin/com/papercliff/app/engine/EngineController.kt` (138)
- `app/src/main/kotlin/com/papercliff/app/engine/DoubleTapDetector.kt` (40)
- `app/src/main/kotlin/com/papercliff/app/engine/LockPlacement.kt` (21)
- `app/src/test/kotlin/com/papercliff/app/engine/EngineControllerTest.kt` (242)
- `app/src/test/kotlin/com/papercliff/app/engine/DoubleTapDetectorTest.kt` (19)
- `app/src/test/kotlin/com/papercliff/app/engine/LockPlacementTest.kt` (14)

Todos están en UTF-8 (comprobado con iconv), igual que el mensaje del commit. `progress.md` no se tocó (es del controlador) y no está en el commit.

## Autorrevisión (diff leído entero)

- Sin código muerto, opciones ni abstracciones de más. Hay tres funciones locales dentro de `handle` que reflejan el vocabulario de las resoluciones: `last`, `due`/`auto` y `advance`/`trigger`.
- `staleLock = true` como valor inicial es redundante con `lockKey == null` (mutación equivalente). Lo dejo porque dice literalmente «empieza desactualizada» (punto 15) y no depende de cómo se detecten los cambios de configuración.
- `due()` comprueba `carouselId !in reset`, aunque con R14 `last = now` ya impide que venza (los intervalos son ≥ 1 min). Lo dejo porque copia, término a término, la definición de «vence» del punto 4 («sin R14»).
- Las ramas `ACTION_MOVE` y `ACTION_CANCEL` del detector no tienen prueba propia: el brief fija 4 pruebas del detector y no añadí más. Son dos líneas de poco riesgo, y la Tarea 12 las ejercita en el dispositivo.
- `LockPlacementTest`: en los dos casos de API 36 paso un id de bloqueo que **contradice** a los flags (flags 1 con id −1, y flags 3 con id 46). Así la prueba demuestra que mandan los flags. Con los datos reales del POCO (flags 1 y un id propio) los dos caminos coinciden y no se distinguirían. Lo explica un comentario en la prueba.

## Interpretaciones (donde el brief y las resoluciones no deciden del todo)

1. **Estado inicial de la pantalla desconocido** (`null`): ni el primer `ScreenOn` ni el primer `ScreenOff` cuentan como repetidos.
   - Hace falta para que el `ScreenOff` que manda la Tarea 12 al crear el motor con la pantalla apagada (nota 10) escriba la foto fija (punto 15).
   - R3 solo se aplica si la pantalla **venía apagada** (`wasOn == false`). En el `ScreenOn` de la creación la pantalla puede llevar rato encendida con el inicio a la vista. Por eso lo vencido que espera no cambia en ese momento: queda en `pending` hasta el siguiente `ScreenOff`. La evaluación general sí se hace.
   - Antes del arreglo I1 de la revisión, ese primer `ScreenOn` aplicaba R3.
2. **«Se ignora» (`ScreenOn`/`ScreenOff` repetidos) y «Tick con la pantalla apagada no hace nada»**: no hay avances ni evaluación. Aun así, antes del temporizador pueden salir:
   - `ResetClock`, porque R14 se mira en cada `handle()`;
   - `BatteryPaused`, porque según el punto 14 «el siguiente suceso lo refleja».

   `pending` también se recalcula.
3. **Evaluación general con `Visible(false)`** y la pantalla encendida: se ejecuta, pero sin pantalla a la vista no puede dar cambios. Solo recalcula `pending`.
4. **Petición del bloqueo STATIC** (desbloqueo o cargador):
   - Se descarta si el bloqueo deja de ser un carrusel STATIC propio: cambio de modo, otro carrusel o comparte el del inicio.
   - Se consume en cada `ScreenOff`. Si en ese momento hay pausa, **se pierde** y no se arrastra, porque «en pausa no aplica nada».
   - Mientras sigue pedida, está en `pending`.
5. **ScreenOff en pausa**: no aplica ningún cambio, pero sí escribe la foto fija si está desactualizada y notifica los colores si estaban pendientes. Pausar detiene los cambios, no la sincronización de lo que ya se ve.
6. **Desactualizada**: cualquier cambio de (`lockMode`, `lock.carouselId`) marca la foto fija como desactualizada. Pasar de STATIC a ANIMATED también la marca, sin efecto, porque con ANIMATED no se escribe nada.
7. **Orden de dos `Advance` en la misma llamada**: primero el animado y después el silencioso. La resolución 17 no fija el orden entre ellos.
8. **`pending` con la pantalla apagada**: incluye lo que vence y se aplicará en `ScreenOn` (R3) o en el siguiente `Visible(true)`.

## Incidencias

- El portátil se reinició a las 20:21, justo al acabar las mutaciones. Después del reinicio:
  - comprobé los 7 archivos: UTF-8 válido, sin bytes NUL, y las 10 líneas mutadas de `EngineController.kt` en su versión original;
  - volví a ejecutar las pruebas (39/39) y la suite completa (109/109) antes del commit.
- Los registros de las mutaciones estaban en el scratchpad (tmpfs) y se perdieron. Sus resultados están arriba, copiados de la salida que vi.
- No usé ningún teléfono ni el emulador: solo pruebas JVM.

## Ronda de arreglos 1 (revisión: I1)

Commit `fd10df1` «Motor: R3 solo si la pantalla venía apagada».

**Qué cambié** (solo I1; el segundo Important, «R5/R7 sin Esperar», lo resolvió el controlador y el código sigue igual):

- `EngineController.kt`: el `ScreenOn` de la creación ya no aplica R3. La línea pasó de `ScreenOn -> plans.filter { … }` a `ScreenOn -> if (wasOn == false) plans.filter { … }`, con un comentario de por qué.
  - `null` sigue sin contar como repetido, así que la evaluación general se hace y el primer `ScreenOff` sigue escribiendo la foto fija.
  - Con «Esperar» (activo por defecto) y un plan vencido, el fondo ya no cambia de golpe delante del usuario al aplicar el fondo ni cuando el sistema reinicia el motor con el inicio a la vista: el cambio queda en `pending` y se aplica en el siguiente `ScreenOff`.
- `EngineControllerTest.kt`: prueba nueva `screenOnAtCreation_dueWait_pendingUntilScreenOff`.
  - Montaje: controlador nuevo con el reloj a los 10 min y el plan con `wait = true`.
  - Comprueba que `ScreenOn` no da ningún `Advance` y deja `pending == {2}`, y que el `ScreenOff` siguiente da `Advance({2}, animate = false)`.
- En el informe, la interpretación 1 queda actualizada.

**Pruebas** (con `export JAVA_HOME=/home/yelbi/.local/opt/jdk-21.0.12.1+1; export PATH="$JAVA_HOME/bin:$PATH"`):

- **RED**, con la prueba nueva y sin el arreglo:
  - Comando: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.*"`.
  - Resultado: `EngineControllerTest > screenOnAtCreation_dueWait_pendingUntilScreenOff FAILED`, `java.lang.AssertionError: expected:<[]> but was:<[Advance(carouselIds=[2], animate=false, transition=FADE)]>` en `EngineControllerTest.kt:68` y `40 tests completed, 1 failed`.
  - Es lo esperado: es el cambio de golpe que describe la revisión. Registro: `t11-fix-red.log`.
- **GREEN**, con el arreglo: el mismo comando da `BUILD SUCCESSFUL`. Las pruebas son 31 + 4 + 5 = **40**, sin fallos (`t11-fix-green.log`).
- **Suite JVM completa**: `./gradlew :app:testDebugUnitTest` da `BUILD SUCCESSFUL`, con **110 pruebas en 17 suites, 0 fallos, 0 errores y 0 omitidas**. Todos los XML se escribieron en esta ejecución (`t11-fix-all.log`).
- Ninguna prueba anterior cambió de resultado: las de R3 hacen antes un `ScreenOn`/`ScreenOff`, así que ya pasaban por `wasOn == false`.

**Totales actualizados**: 40 pruebas en `com.papercliff.app.engine.*`, que son las 32 del brief, 7 de la resolución 23 y 1 de esta revisión.
