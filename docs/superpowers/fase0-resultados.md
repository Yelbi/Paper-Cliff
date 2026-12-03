# Fase 0 — Resultados de la sonda

Plan: `docs/superpowers/plans/2026-11-30-fase0-sonda.md`. Diseño: `docs/superpowers/specs/2026-11-27-paper-cliff-design.md` (§10).

## Teléfonos

| | Emulador | POCO X7 Pro (del usuario) |
|---|---|---|
| Modelo | Google sdk_gphone64_x86_64 (AVD `latidos`) | 2412DPC0AG (`rodin_global`) |
| Android | 16 (API 36) | 16 (API 36) |
| Capa del fabricante | — (AOSP / Pixel) | HyperOS OS3.0.304.0.WOJMIXM |
| Lanzador | `com.google.android.apps.nexuslauncher` | `com.mi.android.globallauncher` |
| Fondo antes de la prueba | `ImageWallpaper` de SystemUI | `com.miui.miwallpaper`: `ImageWallpaper` (inicio) y `MiuiKeyguardPictorialWallpaper` (bloqueo) |
| Admite fondos animados | Sí | Sí |
| Batería | — | 6000 mAh |

## Respuestas (§10 del diseño)

| # | Pregunta | Emulador (30/11) | POCO (30/11: sesión de 10:05 a 10:17 y día de uso de 10:13 a 18:50; noche del 30/11 al 1/12, de 20:00 a 08:33) |
|---|---|---|---|
| 1 | ¿Muestra un fondo animado de terceros en el bloqueo? | **Sí.** El selector pregunta «Home screen / Lock screen / Home screen and lock screen». Con «ambas», `flags=3` y al encender la pantalla `visible=true bloqueo=true`. | **No.** HyperOS aplica la Sonda **solo al inicio** y sin preguntar (`mWhich=1`, `flags=1`). El bloqueo sigue con su propio servicio (`MiuiKeyguardPictorialWallpaper`). |
| 2 | ¿Sabe el motor si se ve en el bloqueo o en el inicio, y puede cambiar al desbloquear con transición? | **Sí.** `isKeyguardLocked` es correcto al hacerse visible. `USER_PRESENT` llega y el «cambio» con fundido se dibuja. Además, ≈1 s antes llega `onCommand("android.wallpaper.keyguardgoingaway")`. | **Sí en el inicio.** `getWallpaperFlags()` = 1 dice que es solo el inicio. El cambio al desbloquear (`USER_PRESENT`) llega siempre. **Ojo:** aparece `visible=true bloqueo=true` unos 20 ms antes de `keyguardgoingaway`, durante la animación de desbloqueo, aunque el motor no esté en el bloqueo. |
| 3 | ¿Llegan los toques del inicio al motor? | **Sí:** `toque DOWN/UP` y `comando android.wallpaper.tap` con un toque en un hueco del inicio. El doble toque no se pudo generar con `adb` (cada `input tap` tarda más de 300 ms). | **Sí.** `DOBLE_TOQUE` reconocido 5 veces, y `android.wallpaper.tap` llega. El lanzador también envía `action_open_recent`, `action_close_recent`, `action_icon_move`, `action_drag_on/off` y `android.home.drop`. Con «Doble toque para bloquear» activado, ocurren las dos cosas: cambia el fondo y se bloquea el teléfono. |
| 4 | ¿Funciona el plan B (`setBitmap(FLAG_LOCK)` al apagar) sin quitar el fondo animado del inicio? | **Sí.** `PLAN_B setBitmap n=1 ok`, el bloqueo muestra «PLAN B #1» en verde (el reloj del sistema toma sus colores) y el inicio sigue con la Sonda (`dumpsys`: sistema = Sonda, bloqueo = ImageWallpaper). Con el plan B, el motor ya no se hace visible en el bloqueo. | **Sí.** `PLAN_B setBitmap n=1..3 ok`. El usuario ve el bloqueo verde con «PLAN B #3», y el inicio sigue con la Sonda. HyperOS lo guarda como fondo fijo de bloqueo (`SET_STATIC`) de su propio servicio. |
| 5 | ¿Sigue vivo el proceso y recibe los sucesos tras horas con la pantalla apagada y sin «Inicio automático»? | — (no aplica en el emulador) | **Sí.** De día, el mismo proceso (pid 4850) vivió de 10:13 a 18:50 sin reiniciarse: 90 apagados y encendidos, 67 `USER_PRESENT`, 78 min con el ahorro de batería activo y 13 tramos de reposo profundo (el más largo, de 32 min). De noche, otro proceso (pid 14817) vivió de las 20:00 del 30/11 a las 08:33 del 1/12 sin reiniciarse: 37 apagados, 25 `USER_PRESENT` y un apagado seguido de **6 h 37 min** (00:23–07:00). `POWER_CONNECTED` llegó 3 veces y `POWER_DISCONNECTED`, 4. **Ojo:** ese apagado largo fue con el cargador puesto, y cargando no hay reposo profundo. Con batería, el reposo profundo solo se vio de día (hasta 32 min). |
| 6 | ¿Puede pedir la ubicación «mientras se usa» estando visible? | Sin permiso concedido: `UBICACION sin permiso`. | **Sí.** 25 lecturas `ok` con el fondo a la vista y la app en segundo plano (su actividad estuvo en primer plano 1 s en todo el día). Fueron por red, con precisión de 12 a 100 m. |
| 7 | ¿`notifyColorsChanged()` recarga el tema del sistema mientras se usa el teléfono? | Se notifica sin errores. | 5 desbloqueos «al momento» y 5 «al apagar», sin errores. El usuario no notó nada raro. Se mantiene la política del diseño (notificar solo con la pantalla apagada), que no cuesta nada. |
| 8 | ¿Cuánto consume? | — | **De día, casi nada:** 0,925 mAh (≈ 0,018 % de la batería) en 8 h 17 min, con 55 cambios, 3472 fotogramas de fundido y 25 consultas de ubicación. Se reparte en CPU 0,853 mAh (17,75 s), wifi 0,027 y pantalla 0,045 (`dumpsys batterystats --usage`, uid 10441). Las estadísticas se reiniciaron solas a las 10:38:10, al desconectar el cable. **De noche, también casi nada.** Las estadísticas del sistema se volvieron a reiniciar y la noche se perdió (las del 2/12 empiezan a las 06:46:31), así que se mide con el contador de CPU de la propia Sonda (`Process.getElapsedCpuTime()`, anotado cada hora). Con la pantalla apagada, de 01:04 a 07:04: 0,175 s de CPU, ≈ 0,0002 % de batería con la `k` de la §8. Toda la noche, de 20:00 a 08:15 y con uso: 13,4 s de CPU (42 cambios, 2060 fotogramas y 22 consultas de ubicación), ≈ 0,012 %. |
| extra | ¿Qué pasa si se cierra la app? | Forzar la detención **quita el fondo animado**, que vuelve al predeterminado. | Cerrarla desde Recientes **no** lo quita (el motor sigue). «Forzar detención» **sí** lo quita (confirmado por el usuario). Hay que volver a activarlo. |
| extra | ¿Puede dejar de ser el fondo sin avisar? | — | **Sí.** A las 18:50:27 se abrió el selector de fondos (motor de vista previa) y a las 18:50:56 el inicio pasó a una foto fija (`mBindSource=SET_STATIC`) y el motor se destruyó. El proceso murió poco después. Volvió a pasar el 1/12 a las 08:33:01, esta vez sin abrir antes el selector de fondos. El 2/12 el inicio y el bloqueo siguen con los fondos de HyperOS (`com.miui.miwallpaper`). Las dos veces lo cambió el usuario (lo confirmó el 3/12): no se vio que HyperOS lo quitara solo. |

## Hallazgos que afectan a la Fase 1

1. **`USER_PRESENT` necesita un receptor `RECEIVER_EXPORTED`** en Android 13+. Con `RECEIVER_NOT_EXPORTED` no llega, porque lo envía SystemUI (un uid de app); `SCREEN_ON/OFF` sí llegan. Afecta a la Tarea 12 del plan de la Fase 1.
2. **El sistema avisa al motor por `onCommand`**, tanto en AOSP como en HyperOS: `android.wallpaper.goingtosleep`, `wakingup`, `keyguardgoingaway` (≈1 s antes que `USER_PRESENT`) y `tap`. Son señales más tempranas y no necesitan receptor. Conviene usarlas, con los receptores como respaldo.
3. **No se puede detectar «estoy en el bloqueo» por estar visible con el bloqueo activo.** En HyperOS da un falso positivo durante la animación de desbloqueo. Hay que usar `getWallpaperFlags()` (API 34+; `FLAG_LOCK` presente) o `WallpaperManager.getWallpaperId(FLAG_LOCK) != -1`, que indica que el bloqueo tiene su propio fondo (API 24+). Cambia la Tarea 11 (`LockPresenceDetector`) y la Tarea 12.
4. **En HyperOS el bloqueo siempre va por el plan B** (foto fija cambiada al apagar la pantalla). Funciona. Los videos del carrusel de bloqueo se verán como un fotograma fijo, como ya decía el diseño.
5. **Las versiones actuales de AndroidX piden compileSdk 37.** `androidx.core` 1.19.x exige compileSdk 37 y en esta laptop solo está la plataforma 36. En la Fase 1, o se instala `platforms;android-37` con `sdkmanager` (ya existe `cmdline-tools/latest`) y se compila con 37 (manteniendo targetSdk 36), o se bajan las versiones del catálogo.
6. **Forzar la detención quita el fondo.** Además, Android cancela los trabajos programados de una app detenida a la fuerza, así que `WallpaperCheckWorker` no avisaría en ese caso; solo quedaría el aviso de Inicio al abrir la app. Cerrar desde Recientes en HyperOS no le afecta.
7. **El doble toque choca con «Doble toque para bloquear» de HyperOS** cuando esa opción está activada. Conviene avisarlo en Ajustes, junto al interruptor «Doble toque para cambiar».
8. **El fondo puede dejar de ser Paper Cliff en cualquier momento** (el 30/11 a las 18:50 y el 1/12 a las 08:33 lo cambió el propio usuario; fila «extra» de la tabla). Es el caso que cubren el aviso de Inicio (Tarea 15) y `WallpaperCheckWorker` (Tarea 19), que se encola al destruirse el último motor que no es de vista previa. No cambia el plan, pero confirma que hace falta.

## §8. Coeficientes de batería

Datos del día de uso del 30/11: de 10:38:10 (reinicio automático de las estadísticas) a 19:57. La batería, según el teléfono, tiene 5242 mAh de capacidad aprendida (6000 de fábrica).

- `k` (% de batería por segundo de CPU del proceso) = **0.0009168**, que sale de 0,853 mAh de CPU ÷ 5242 mAh × 100 ÷ 17,75 s de CPU. Solo se cuenta la CPU: el wifi de la Sonda venía de las consultas de ubicación, que la Fase 1 no hace. Con el total de la Sonda (0,925 mAh) saldría 0.0009941, y con 6000 mAh, 0.0008009.
- `p` (% de batería por minuto de pantalla encendida) = **0.2091**, que sale de un 71 % descargado con la pantalla encendida ÷ 339,5 min (5 h 39 min 30 s). Es un día de uso intenso: 3 h de video y 4 h de audio.

## Conclusiones sobre las suposiciones de la Fase 1

- Plan B del bloqueo (`setBitmap(FLAG_LOCK)` al apagar): **se cumple** (emulador y POCO).
- Doble toque por `onTouchEvent` y `onCommand("android.wallpaper.tap")`: **se cumple** (21 dobles toques el 30/11).
- `notifyColorsChanged()` con la pantalla apagada: **se cumple** (59 avisos, sin errores ni quejas del usuario).
- `LockPlacement` con `getWallpaperFlags()`: **se cumple** (`flags=1` en las 318 líneas del POCO).
- Receptor con `RECEIVER_EXPORTED`: **se cumple** (67 `USER_PRESENT`).
- El motor sigue vivo con la app cerrada: **se cumple** de día (8 h 37 min) y de noche (12 h 33 min, con 6 h 37 min seguidas de pantalla apagada mientras cargaba). `POWER_CONNECTED` llega con la app cerrada. Sin cargador, el reposo profundo solo se probó en tramos de hasta 32 min.
- `k` y `p`: ya están (§8). La Tarea 18 los usa en lugar de los provisionales.
- Fuera de la Fase 1: el motor **sí** puede pedir la ubicación «mientras se usa» estando visible, así que la decisión 10 de la §11 del diseño (pedir «Todo el tiempo») no hace falta para las reglas de lugar de la Fase 4.
