# Tarea 11: resoluciones del controlador

Completan las reglas R1–R15 del brief donde este no decide. Si algo de aquí choca con el brief, manda esto: son decisiones del controlador, ya anotadas en el registro.

## Definiciones

1. **Pantalla que se ve** (`shown`): ninguna si la pantalla está apagada o el motor no está visible. Con `lockMode = STATIC`, `HOME` (R15). Con `ANIMATED`, `LOCK` si `keyguard` y `HOME` si no.
2. **Mismo carrusel:** si `lock.carouselId == home.carouselId`, es un solo carrusel. Se ve si se ve cualquiera de sus dos pantallas, sale una sola vez en cada `Advance` y avanza una sola vez.
3. **Último cambio efectivo** de un carrusel: `max(plan.lastChangeAt, momento del último Advance que emitió este controlador para ese id)`. Lo usan «vence», el minuto de R5 y el próximo vencimiento de R11.
   - Motivo: T12 actualiza la configuración después de `repo.advance`, de forma asíncrona. Si llegan sucesos seguidos con la configuración vieja (por ejemplo, `ScreenOn` y luego `Visible`), no puede salir un segundo cambio.
   - R14 se comprueba con `plan.lastChangeAt`. Si salta, se emite `ResetClock`, el plan no vence y, durante esa llamada, su último cambio efectivo es `now`. Así el temporizador se programa desde ahora.
4. **Vence**, como en el brief: `itemCount > 1`, sin pausa ni pausa por batería, sin R14, y `now − últimoCambioEfectivo ≥ intervalo`.
5. **Ningún avance**, ni manual ni automático, para planes con `itemCount < 2`.
6. **Manuales:** `Skip` y `DoubleTap` funcionan con pausa y con pausa por batería. R9 solo bloquea el intervalo, el desbloqueo y el cargador.
7. **animate = la pantalla de ese carrusel se ve** en todos los disparadores (R5, R7 y R8). En el caso normal de R5, con el inicio visible tras desbloquear, da lo mismo que el brief.

## Sucesos

8. **Tick** quiere decir «evaluar ahora». Tiene que ser seguro en cualquier momento, porque T12 también lo enviará al recargar la configuración. Con la pantalla apagada no hace nada, salvo `CancelTick`.
9. **Evaluación general.** La ejecutan `Tick`, `Visible(true)`, `ScreenOn` (después de R3), `UserPresent`, `PowerConnected`, `Skip`, `DoubleTap` y `Battery`, siempre con la pantalla encendida:
   - El plan de la pantalla que se ve, si vence: sin espera → `Advance` animado (R1); con espera → `pending` (R2).
   - Con `ANIMATED` y el inicio a la vista, el bloqueo (si es otro carrusel) que vence → `Advance` silencioso (R4), espere o no.
   - Lo demás que vence (su pantalla no se ve: hay una app abierta, o se ve el bloqueo y vence el inicio) → `pending` hasta que se vea (entonces R1/R2) o hasta `ScreenOff`.
   - El bloqueo con `STATIC` nunca avanza aquí (ver el punto 15).
10. **ScreenOn:**
    - Si la pantalla ya estaba encendida, se ignora y solo sale la acción del temporizador. Lo mismo con `ScreenOff` repetido.
    - Si no, R3: lo que vence y espera avanza en silencio, aunque `Visible(true)` haya llegado antes que el broadcast. Después, la evaluación general.
    - Excepción: con `STATIC`, el bloqueo nunca avanza en `ScreenOn`, porque su foto fija ya se está viendo.
11. **ScreenOff:**
    - Pone la pantalla apagada y el motor no visible.
    - Aplica en silencio todo lo que vence (esté en `pending` o no) y el bloqueo `STATIC` pedido (punto 15), en un único `Advance`. En pausa no aplica nada.
    - Después emite `WriteStaticLock` (punto 15), `NotifyColors` si hubo cambio ahora o había colores pendientes (R12), y `CancelTick`.
12. **Pantalla apagada = momento ScreenOff.** Un cambio que ocurre con la pantalla ya apagada (por ejemplo, `PowerConnected`) es silencioso y emite `NotifyColors` en el acto. Si toca (punto 15), también `WriteStaticLock`.
13. **Visible(v, kg)** guarda los dos valores. **UserPresent** pone `keyguard = false`, porque en el POCO no llega otro `Visible` al desbloquear y si no el doble toque quedaría bloqueado. Después aplica R5 y la evaluación general: si el inicio vence por intervalo y además salta R5, sale un único `Advance` animado.
14. **Batería (R10):**
    - El estado se recalcula en cada `handle()` con la última lectura de `Battery` y la configuración actual. Si se desactiva `lowBatteryPause` o cambia el umbral, el siguiente suceso lo refleja.
    - `pct < umbral` sin cargar pone la pausa; `pct ≥ umbral` o cargando la quita.
    - `BatteryPaused(x)` sale solo cuando cambia el estado.

## Plan B (`lockMode = STATIC`)

15. **El bloqueo con STATIC:**
    - Su intervalo vencido solo se aplica en `ScreenOff` (R13), espere o no. Mientras tanto está en `pending`.
    - El desbloqueo (R5) y el cargador (R7) no lo avanzan en el acto: lo dejan pedido (en `pending`) y se aplica en el siguiente `ScreenOff`, una sola vez aunque además venza. Con la pantalla ya apagada, se aplica en el acto (punto 12).
    - `Skip(LOCK)` avanza en el acto, porque lo pide el usuario (R8), y deja la foto fija **desactualizada**.
    - Si el bloqueo y el inicio comparten carrusel, el bloqueo no tiene avances propios: avanza con el inicio. Cada avance con la pantalla encendida deja la foto fija desactualizada.
    - `WriteStaticLock` sale en un momento ScreenOff, después del `Advance`, si el bloqueo avanzó ahora o la foto fija está desactualizada. Además hace falta que haya plan de bloqueo con `itemCount ≥ 1`. Luego deja de estar desactualizada.
    - La foto fija **empieza desactualizada**: el primer `ScreenOff` después de crear el controlador la escribe aunque no venza nada. Si no, el bloqueo del POCO seguiría con la foto de HyperOS hasta el primer vencimiento.
    - Vuelve a estar desactualizada si `lockMode` pasa a `STATIC` o si cambia `lock.carouselId`.
16. **`fun contentChanged()`**: método público nuevo en `EngineController`, sin suceso.
    - Marca la foto fija como desactualizada y los colores como pendientes.
    - Lo llamará T12 al recargar, porque la edición o la foto pudo cambiar sin un `Advance`.
    - Si no existiera, al cambiar el filtro de la foto del bloqueo en el POCO no se vería hasta el siguiente cambio.

## Acciones y `pending`

17. **Orden de las acciones** en cada `handle()`:
    1. `ResetClock`.
    2. `BatteryPaused`.
    3. `Advance`, como mucho uno animado (solo el carrusel que se ve) y uno silencioso. Un id nunca va en los dos. `transition` es la del plan del inicio si su carrusel está en el conjunto y, si no, la del bloqueo.
    4. `WriteStaticLock`.
    5. `NotifyColors`.
    6. **Exactamente una** acción de temporizador, al final: `ScheduleTick(at)` o `CancelTick` (R11). Así T12 siempre reprograma.
18. **R11:** `ScheduleTick(últimoCambioEfectivo + intervalo)` del plan de la pantalla que se ve, si no espera, tiene `itemCount ≥ 2` y no hay pausa. Si no se cumple, `CancelTick`. Tras un `Advance` en esa misma llamada, cuenta desde `now` (punto 3). **Cambiado en la revisión final (Important 3):** con la pantalla encendida, `ScheduleTick` en el próximo vencimiento futuro de cualquier plan, también con «Esperar» (nunca en uno ya vencido); ver commit 562663b.
19. **`pending`** se recalcula en cada `handle()`: ids con un cambio decidido pero aplazado.
    - Lo vencido que espera a `ScreenOff`.
    - El inicio vencido que espera a verse.
    - El bloqueo `STATIC` vencido o pedido.

## DoubleTapDetector

20. **Toque y doble toque:**
    - Un toque es `DOWN`→`UP` que dura `≤ maxTapMs` y se mueve `≤ slopPx`.
    - Hay doble toque cuando el `UP` del segundo toque llega `≤ timeoutMs` después del `UP` del primero y su `DOWN` está a `≤ slopPx` del primero.
    - Devuelve `true` en ese `UP` y se reinicia: un tercer toque empieza de cero.
    - `ACTION_CANCEL` (3) reinicia. `ACTION_MOVE` (2) solo cuenta para el desplazamiento.
    - Usa las constantes `MotionEvent.ACTION_*`, que el compilador inserta como enteros, o 0/1/2/3, para que se pruebe en la JVM sin Robolectric.
21. **R6** exige pantalla encendida, motor visible y `keyguard == false`, el último valor conocido (el punto 13 lo pone a `false` al desbloquear).

## Pruebas

22. **FakeClock:** va en `app/src/test/kotlin/com/papercliff/app/testing/FakeClock.kt`: `class FakeClock(var t: Long) : Clock { override fun now() = t }`. Otras tareas lo reutilizarán.
23. **Pruebas pedidas:** las 32 del brief, con esos nombres, más estas (los nombres los pones tú):
    - Punto 3: con la configuración vieja, `ScreenOn` y luego `Visible(true)` no dan un segundo cambio.
    - Punto 13: el doble toque funciona después de `UserPresent` sin un `Visible` nuevo.
    - Punto 15, tres casos:
      - El primer `ScreenOff` con STATIC escribe sin que venza nada.
      - `Skip(LOCK)` con STATIC avanza en el acto y escribe en el siguiente `ScreenOff`.
      - El desbloqueo con STATIC aplaza el bloqueo a `ScreenOff`, con un único `Advance`.
    - Punto 16: `contentChanged()` y luego `ScreenOff` dan `WriteStaticLock` y `NotifyColors` sin `Advance`.
    - Punto 6: `DoubleTap` en pausa avanza.

    Di en el informe cuántas hay en total.

- **Ronda 1.1 (3/12):** en el plan B, con el carrusel del bloqueo a 0 fotos, `staleLock = true` (commit 97d7357), para que la foto fija se reescriba en cuanto vuelva a haber una sola foto y se quite el NO_ITEMS del bloqueo.
