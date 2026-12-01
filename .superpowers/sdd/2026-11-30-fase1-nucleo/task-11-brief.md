### Task 11: Lógica del motor (sin Android)

> Antes de empezar, leer `docs/superpowers/fase0-resultados.md` (ver «Global Constraints»).

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/engine/{EngineModels.kt, EngineController.kt, DoubleTapDetector.kt, LockPlacement.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/engine/{EngineControllerTest.kt, DoubleTapDetectorTest.kt, LockPlacementTest.kt}`

**Interfaces:**
- Consumes: `Rhythm`, `Screen`, `Transition` y `Clock` (Tarea 4), y `LockScreenMode` (Tarea 8).
- Produces:
  - `enum class LockMode { ANIMATED, STATIC }`
  - `data class ScreenPlan(val carouselId: Long, val rhythm: Rhythm, val lastChangeAt: Long, val itemCount: Int)`
  - `data class EngineConfig(val lock: ScreenPlan?, val home: ScreenPlan?, val paused: Boolean, val masterDoubleTap: Boolean, val masterScreenOffOnly: Boolean, val lowBatteryPause: Boolean, val lowBatteryThreshold: Int, val lockMode: LockMode)`
  - `sealed interface EngineEvent { ScreenOn; ScreenOff; data class Visible(val visible: Boolean, val keyguard: Boolean); UserPresent; PowerConnected; DoubleTap; Tick; data class Skip(val screens: Set<Screen>); data class Battery(val pct: Int, val charging: Boolean) }`
  - `sealed interface EngineAction { data class Advance(val carouselIds: Set<Long>, val animate: Boolean, val transition: Transition); data class ScheduleTick(val atMillis: Long); CancelTick; NotifyColors; WriteStaticLock; data class ResetClock(val carouselIds: Set<Long>); data class BatteryPaused(val paused: Boolean) }`
  - `class EngineController(clock: Clock) { fun handle(e: EngineEvent, c: EngineConfig): List<EngineAction>; val pending: Set<Long> }`
  - `class DoubleTapDetector(slopPx: Float, timeoutMs: Long = 300, maxTapMs: Long = 250) { fun onTouch(action: Int, x: Float, y: Float, t: Long): Boolean }`
  - `object LockPlacement { fun resolve(mode: LockScreenMode, sdkInt: Int, engineFlags: Int?, lockWallpaperId: Int): LockMode }`. Con `ANIMATED` o `STATIC` en el ajuste, se usa eso. Con `AUTO`:
    - Si `sdkInt >= 34` y hay `engineFlags`: ANIMATED si incluyen `FLAG_LOCK` (2); si no, STATIC.
    - Si no: ANIMATED si `lockWallpaperId == -1` (el bloqueo no tiene fondo propio y muestra el nuestro); si no, STATIC.
    - Datos reales de la Fase 0: el emulador con «ambas» da flags 3; el POCO con HyperOS da flags 1 y el bloqueo tiene su propio id.
- **Reglas** (cada una tiene su prueba en el paso 1). «Vence» quiere decir `itemCount > 1 && now − lastChangeAt ≥ interval`, sin pausa ni pausa por batería. «Espera» quiere decir `waitScreenOff || masterScreenOffOnly`.
  - **R1.** Si vence con su pantalla visible y no espera → `Advance(animate = true)`.
  - **R2.** Si vence con su pantalla visible y espera → queda en `pending` y se aplica en `ScreenOff` con `animate = false`.
  - **R3.** En `ScreenOn`, lo que venció con la pantalla apagada y espera → `Advance(animate = false)`. Lo que venció y no espera → `Advance(animate = true)` en el siguiente `Visible(true)`.
  - **R4.** El bloqueo que vence mientras se ve el inicio → `Advance(animate = false)` en el siguiente `Tick` o `ScreenOff`.
  - **R5.** Con `UserPresent`, los carruseles con `trig.unlock` y al menos 60 000 ms desde su último cambio avanzan: el del inicio con `animate = true` y el del bloqueo con `animate = false`. Si es el mismo carrusel, un solo `Advance(animate = true)`.
  - **R6.** `DoubleTap` sin bloqueo, con `masterDoubleTap` y el `trig.doubleTap` del carrusel del inicio → `Advance({inicio}, true)`.
  - **R7.** `PowerConnected` con `trig.charge` → `Advance` (animado si su pantalla se ve).
  - **R8.** `Skip(screens)` → `Advance(animate = visible)`, también en pausa.
  - **R9.** En pausa no hay ningún avance automático (intervalo, desbloqueo ni cargador).
  - **R10.** `Battery(pct < umbral, charging = false)` con `lowBatteryPause` → `BatteryPaused(true)` y se comporta como R9. Al cargar o al pasar del umbral → `BatteryPaused(false)`.
  - **R11.** `ScheduleTick` solo con pantalla encendida y visible, para pantallas que no esperan, en el próximo vencimiento. Si no aplica, `CancelTick`.
  - **R12.** Un cambio con la pantalla encendida deja los colores pendientes, y `ScreenOff` emite `NotifyColors`. Un cambio en `ScreenOff` emite `NotifyColors` en ese momento.
  - **R13.** Con `lockMode = STATIC`, el bloqueo solo avanza en `ScreenOff` y, después de ese `Advance`, emite `WriteStaticLock`.
  - **R14.** Si `now < lastChangeAt − 60 000` (el reloj fue hacia atrás) → `ResetClock`, y no vence.
  - **R15.** Con `lockMode = STATIC`, el motor solo se ve en el inicio. Un `Visible(true, keyguard = true)` cuenta como inicio visible: en HyperOS ocurre durante la animación de desbloqueo.

- [ ] **Paso 1: escribir las pruebas que fallan.** Hay una por regla, con estos nombres y lo que comprueban:
  - `dueWhileVisible_noWait_advancesAnimated` (R1)
  - `dueWhileVisible_wait_pendingUntilScreenOff` (R2)
  - `dueDuringOff_wait_silentAtScreenOn` y `dueDuringOff_noWait_animatedAtVisible` (R3)
  - `lockDueWhileOnHome_silent` (R4)
  - `unlock_afterMinute_homeAnimated_lockSilent`, `unlock_withinMinute_ignored` y `unlock_sameCarousel_singleAdvance` (R5)
  - `doubleTap_enabled_advancesHome`, `doubleTap_masterOff_ignored`, `doubleTap_carouselOff_ignored` y `doubleTap_onKeyguard_ignored` (R6)
  - `charger_trigger_advances` (R7)
  - `skip_worksWhilePaused` (R8)
  - `paused_blocksAutomatic` (R9)
  - `lowBattery_pausesAndResumesOnCharge` (R10)
  - `tick_onlyForVisibleNoWait_atNextDue` y `singleItem_noTick_noAdvance` (R11)
  - `colors_notifiedAtScreenOff` y `changeAtScreenOff_notifiesNow` (R12)
  - `staticLock_advancesOnlyAtScreenOff_thenWrites` (R13)
  - `clockBackwards_resetsLastChange` (R14)
  - `staticLock_visibleWithKeyguard_countsAsHome` (R15)

  Por ejemplo:

```kotlin
@Test fun dueWhileVisible_noWait_advancesAnimated() {
    val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, interval = 10, wait = false, last = 0))
    ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * 60_000L
    assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(Tick, cfg).filterIsInstance<Advance>())
}
```

  `DoubleTapDetectorTest`:
  - `twoQuickTaps_true`: los segundos `UP` a menos de 300 ms.
  - `slowTaps_false`: a 400 ms.
  - `farApart_false`: a 100 px con `slop` de 48.
  - `longPressThenTap_false`: el primero dura 600 ms.

  `LockPlacementTest`:
  - `auto_api36_flagsHomeOnly_isStatic` (flags 1, el caso del POCO).
  - `auto_api36_flagsBoth_isAnimated` (flags 3, el caso del emulador).
  - `auto_api33_noSeparateLock_isAnimated` (`lockWallpaperId = -1`).
  - `auto_api33_separateLock_isStatic` (`lockWallpaperId = 46`).
  - `manual_overridesAuto` (`STATIC` con flags 3 → STATIC).
- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.engine.*"`
  - Expected: no compila.
- [ ] **Paso 3: implementar** `EngineController`, `DoubleTapDetector` y `LockPlacement` con las firmas y reglas de arriba.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 32 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Lógica del motor: cuándo cambiar, disparadores, pausa, colores y plan B"`

