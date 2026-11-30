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

| # | Pregunta | Emulador (30/11) | POCO (30/11, 10:05–10:17) |
|---|---|---|---|
| 1 | ¿Muestra un fondo animado de terceros en el bloqueo? | **Sí.** El selector pregunta «Home screen / Lock screen / Home screen and lock screen». Con «ambas», `flags=3` y al encender la pantalla `visible=true bloqueo=true`. | **No.** HyperOS aplica la Sonda **solo al inicio** y sin preguntar (`mWhich=1`, `flags=1`). El bloqueo sigue con su propio servicio (`MiuiKeyguardPictorialWallpaper`). |
| 2 | ¿Sabe el motor si se ve en el bloqueo o en el inicio, y puede cambiar al desbloquear con transición? | **Sí.** `isKeyguardLocked` es correcto al hacerse visible. `USER_PRESENT` llega y el «cambio» con fundido se dibuja. Además, ≈1 s antes llega `onCommand("android.wallpaper.keyguardgoingaway")`. | **Sí en el inicio.** `getWallpaperFlags()` = 1 dice que es solo el inicio. El cambio al desbloquear (`USER_PRESENT`) llega siempre. **Ojo:** aparece `visible=true bloqueo=true` unos 20 ms antes de `keyguardgoingaway`, durante la animación de desbloqueo, aunque el motor no esté en el bloqueo. |
| 3 | ¿Llegan los toques del inicio al motor? | **Sí:** `toque DOWN/UP` y `comando android.wallpaper.tap` con un toque en un hueco del inicio. El doble toque no se pudo generar con `adb` (cada `input tap` tarda más de 300 ms). | **Sí.** `DOBLE_TOQUE` reconocido 5 veces, y `android.wallpaper.tap` llega. El lanzador también envía `action_open_recent`, `action_close_recent`, `action_icon_move`, `action_drag_on/off` y `android.home.drop`. Con «Doble toque para bloquear» activado, ocurren las dos cosas: cambia el fondo y se bloquea el teléfono. |
| 4 | ¿Funciona el plan B (`setBitmap(FLAG_LOCK)` al apagar) sin quitar el fondo animado del inicio? | **Sí.** `PLAN_B setBitmap n=1 ok`, el bloqueo muestra «PLAN B #1» en verde (el reloj del sistema toma sus colores) y el inicio sigue con la Sonda (`dumpsys`: sistema = Sonda, bloqueo = ImageWallpaper). Con el plan B, el motor ya no se hace visible en el bloqueo. | **Sí.** `PLAN_B setBitmap n=1..3 ok`. El usuario ve el bloqueo verde con «PLAN B #3», y el inicio sigue con la Sonda. HyperOS lo guarda como fondo fijo de bloqueo (`SET_STATIC`) de su propio servicio. |
| 5 | ¿Sigue vivo el proceso y recibe los sucesos tras horas con la pantalla apagada y sin «Inicio automático»? | — (no aplica en el emulador) | pendiente (noche del 30/11) |
| 6 | ¿Puede pedir la ubicación «mientras se usa» estando visible? | Sin permiso concedido: `UBICACION sin permiso`. | Permiso preciso «mientras se usa» concedido. La única lectura (`ok`, red, 100 m) fue justo al reactivar la Sonda, con su actividad en primer plano, así que no cuenta. Prueba válida pendiente: registro de la noche. |
| 7 | ¿`notifyColorsChanged()` recarga el tema del sistema mientras se usa el teléfono? | Se notifica sin errores. | 5 desbloqueos «al momento» y 5 «al apagar», sin errores. El usuario no notó nada raro. Se mantiene la política del diseño (notificar solo con la pantalla apagada), que no cuesta nada. |
| 8 | ¿Cuánto consume? | — | pendiente. Estadísticas reiniciadas el 30/11 a las 10:17:38; uid de la Sonda: 10441. |
| extra | ¿Qué pasa si se cierra la app? | Forzar la detención **quita el fondo animado**, que vuelve al predeterminado. | Cerrarla desde Recientes **no** lo quita (el motor sigue). «Forzar detención» **sí** lo quita (confirmado por el usuario). Hay que volver a activarlo. |

## Hallazgos que afectan a la Fase 1

1. **`USER_PRESENT` necesita un receptor `RECEIVER_EXPORTED`** en Android 13+. Con `RECEIVER_NOT_EXPORTED` no llega, porque lo envía SystemUI (un uid de app); `SCREEN_ON/OFF` sí llegan. Afecta a la Tarea 12 del plan de la Fase 1.
2. **El sistema avisa al motor por `onCommand`**, tanto en AOSP como en HyperOS: `android.wallpaper.goingtosleep`, `wakingup`, `keyguardgoingaway` (≈1 s antes que `USER_PRESENT`) y `tap`. Son señales más tempranas y no necesitan receptor. Conviene usarlas, con los receptores como respaldo.
3. **No se puede detectar «estoy en el bloqueo» por estar visible con el bloqueo activo.** En HyperOS da un falso positivo durante la animación de desbloqueo. Hay que usar `getWallpaperFlags()` (API 34+; `FLAG_LOCK` presente) o `WallpaperManager.getWallpaperId(FLAG_LOCK) != -1`, que indica que el bloqueo tiene su propio fondo (API 24+). Cambia la Tarea 11 (`LockPresenceDetector`) y la Tarea 12.
4. **En HyperOS el bloqueo siempre va por el plan B** (foto fija cambiada al apagar la pantalla). Funciona. Los videos del carrusel de bloqueo se verán como un fotograma fijo, como ya decía el diseño.
5. **Las versiones actuales de AndroidX piden compileSdk 37.** `androidx.core` 1.19.x exige compileSdk 37 y en esta laptop solo está la plataforma 36. En la Fase 1, o se instala `platforms;android-37` con `sdkmanager` (ya existe `cmdline-tools/latest`) y se compila con 37 (manteniendo targetSdk 36), o se bajan las versiones del catálogo.
6. **Forzar la detención quita el fondo.** Además, Android cancela los trabajos programados de una app detenida a la fuerza, así que `WallpaperCheckWorker` no avisaría en ese caso; solo quedaría el aviso de Inicio al abrir la app. Cerrar desde Recientes en HyperOS no le afecta.
7. **El doble toque choca con «Doble toque para bloquear» de HyperOS** cuando esa opción está activada. Conviene avisarlo en Ajustes, junto al interruptor «Doble toque para cambiar».

## §8. Coeficientes de batería

- `k` (% de batería por segundo de CPU del proceso): pendiente.
- `p` (% de batería por minuto de pantalla encendida): pendiente.

## Conclusiones sobre las suposiciones de la Fase 1

Pendiente de la noche (preguntas 5, 6 y 8).
