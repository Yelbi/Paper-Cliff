package com.papercliff.app.engine

import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.domain.Transition
import com.papercliff.app.domain.Triggers
import com.papercliff.app.engine.EngineAction.Advance
import com.papercliff.app.engine.EngineAction.BatteryPaused
import com.papercliff.app.engine.EngineAction.CancelTick
import com.papercliff.app.engine.EngineAction.NotifyColors
import com.papercliff.app.engine.EngineAction.ResetClock
import com.papercliff.app.engine.EngineAction.ScheduleTick
import com.papercliff.app.engine.EngineAction.WriteStaticLock
import com.papercliff.app.engine.EngineEvent.Battery
import com.papercliff.app.engine.EngineEvent.DoubleTap
import com.papercliff.app.engine.EngineEvent.PowerConnected
import com.papercliff.app.engine.EngineEvent.ScreenOff
import com.papercliff.app.engine.EngineEvent.ScreenOn
import com.papercliff.app.engine.EngineEvent.Skip
import com.papercliff.app.engine.EngineEvent.Tick
import com.papercliff.app.engine.EngineEvent.UserPresent
import com.papercliff.app.engine.EngineEvent.Visible
import com.papercliff.app.testing.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Test

private const val MIN = 60_000L

class EngineControllerTest {
    private fun plan(id: Long, interval: Int = 10, wait: Boolean = false, last: Long = 0, items: Int = 5, unlock: Boolean = true, doubleTap: Boolean = true, charge: Boolean = false, transition: Transition = Transition.FADE) =
        ScreenPlan(id, Rhythm(intervalMin = interval, transition = transition, triggers = Triggers(unlock = unlock, doubleTap = doubleTap, charge = charge, waitScreenOff = wait)), last, items)

    private fun config(lock: ScreenPlan? = null, home: ScreenPlan? = null, paused: Boolean = false, masterDoubleTap: Boolean = true, lockMode: LockMode = LockMode.ANIMATED) =
        EngineConfig(lock, home, paused, masterDoubleTap, masterScreenOffOnly = false, lowBatteryPause = true, lowBatteryThreshold = 20, lockMode = lockMode)

    /** Pantalla encendida y motor visible (con o sin bloqueo); devuelve los Advance del doble toque. */
    private fun doubleTapAdvances(cfg: EngineConfig, keyguard: Boolean = false): List<Advance> {
        val ctl = EngineController(FakeClock(0)); ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard), cfg)
        return ctl.handle(DoubleTap, cfg).filterIsInstance<Advance>()
    }

    // R1
    @Test fun dueWhileVisible_noWait_advancesAnimated() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, interval = 10, wait = false, last = 0))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * 60_000L
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(Tick, cfg).filterIsInstance<Advance>())
    }

    // R2
    @Test fun dueWhileVisible_wait_pendingUntilScreenOff() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, wait = true))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * MIN
        assertEquals(emptyList<Advance>(), ctl.handle(Tick, cfg).filterIsInstance<Advance>()); assertEquals(setOf(2L), ctl.pending)
        assertEquals(listOf(Advance(setOf(2L), animate = false, Transition.FADE)), ctl.handle(ScreenOff, cfg).filterIsInstance<Advance>()); assertEquals(emptySet<Long>(), ctl.pending)
    }

    // R3
    @Test fun dueDuringOff_wait_silentAtScreenOn() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, wait = true))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); ctl.handle(ScreenOff, cfg); clock.t = 10 * MIN
        assertEquals(listOf(Advance(setOf(2L), animate = false, Transition.FADE)), ctl.handle(ScreenOn, cfg).filterIsInstance<Advance>())
    }

    // R3 solo si la pantalla venía apagada: al crear el motor puede llevar rato encendida con el inicio a la vista.
    @Test fun screenOnAtCreation_dueWait_pendingUntilScreenOff() {
        val ctl = EngineController(FakeClock(10 * MIN)); val cfg = config(home = plan(id = 2, wait = true))
        assertEquals(emptyList<Advance>(), ctl.handle(ScreenOn, cfg).filterIsInstance<Advance>()); assertEquals(setOf(2L), ctl.pending)
        assertEquals(listOf(Advance(setOf(2L), animate = false, Transition.FADE)), ctl.handle(ScreenOff, cfg).filterIsInstance<Advance>())
    }

    @Test fun dueDuringOff_noWait_animatedAtVisible() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, wait = false))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); ctl.handle(ScreenOff, cfg); clock.t = 10 * MIN
        assertEquals(emptyList<Advance>(), ctl.handle(ScreenOn, cfg).filterIsInstance<Advance>())
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(Visible(true, keyguard = false), cfg).filterIsInstance<Advance>())
    }

    // R4: el bloqueo avanza en silencio aunque espere.
    @Test fun lockDueWhileOnHome_silent() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1, interval = 5, wait = true), home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 5 * MIN
        assertEquals(listOf(Advance(setOf(1L), animate = false, Transition.FADE)), ctl.handle(Tick, cfg).filterIsInstance<Advance>())
    }

    // R5: cada Advance lleva la transición de su carrusel.
    @Test fun unlock_afterMinute_homeAnimated_lockSilent() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1, transition = Transition.CUT), home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); clock.t = MIN
        assertEquals(
            listOf(Advance(setOf(2L), animate = true, Transition.FADE), Advance(setOf(1L), animate = false, Transition.CUT)),
            ctl.handle(UserPresent, cfg).filterIsInstance<Advance>(),
        )
    }

    @Test fun unlock_withinMinute_ignored() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1), home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); clock.t = MIN - 1
        assertEquals(emptyList<Advance>(), ctl.handle(UserPresent, cfg).filterIsInstance<Advance>())
    }

    @Test fun unlock_sameCarousel_singleAdvance() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val both = plan(id = 3); val cfg = config(lock = both, home = both)
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); clock.t = MIN
        assertEquals(listOf(Advance(setOf(3L), animate = true, Transition.FADE)), ctl.handle(UserPresent, cfg).filterIsInstance<Advance>())
    }

    // R6
    @Test fun doubleTap_enabled_advancesHome() { assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), doubleTapAdvances(config(home = plan(id = 2)))) }
    @Test fun doubleTap_masterOff_ignored() { assertEquals(emptyList<Advance>(), doubleTapAdvances(config(home = plan(id = 2), masterDoubleTap = false))) }
    @Test fun doubleTap_carouselOff_ignored() { assertEquals(emptyList<Advance>(), doubleTapAdvances(config(home = plan(id = 2, doubleTap = false)))) }
    @Test fun doubleTap_onKeyguard_ignored() { assertEquals(emptyList<Advance>(), doubleTapAdvances(config(home = plan(id = 2)), keyguard = true)) }

    // R7: solo el carrusel con «Al conectar el cargador».
    @Test fun charger_trigger_advances() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1), home = plan(id = 2, charge = true))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg)
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(PowerConnected, cfg).filterIsInstance<Advance>())
    }

    // R8: animado solo el que se ve.
    @Test fun skip_worksWhilePaused() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1), home = plan(id = 2), paused = true)
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg)
        assertEquals(
            listOf(Advance(setOf(2L), animate = true, Transition.FADE), Advance(setOf(1L), animate = false, Transition.FADE)),
            ctl.handle(Skip(setOf(LOCK, HOME)), cfg).filterIsInstance<Advance>(),
        )
    }

    // R9
    @Test fun paused_blocksAutomatic() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1, charge = true), home = plan(id = 2, charge = true), paused = true)
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); clock.t = 10 * MIN
        for (e in listOf(Tick, UserPresent, PowerConnected, ScreenOff)) assertEquals(emptyList<Advance>(), ctl.handle(e, cfg).filterIsInstance<Advance>())
    }

    // R10
    @Test fun lowBattery_pausesAndResumesOnCharge() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg)
        assertEquals(listOf(BatteryPaused(true), CancelTick), ctl.handle(Battery(10, charging = false), cfg))
        clock.t = 10 * MIN; assertEquals(listOf(CancelTick), ctl.handle(Tick, cfg))
        assertEquals(listOf(BatteryPaused(false), Advance(setOf(2L), animate = true, Transition.FADE), ScheduleTick(20 * MIN)), ctl.handle(Battery(10, charging = true), cfg))
    }

    // R11: con la pantalla encendida, en el próximo vencimiento futuro de cualquier plan, se vea o no.
    @Test fun tick_screenOn_atNextFutureDue() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2))
        assertEquals(listOf(ScheduleTick(10 * MIN)), ctl.handle(ScreenOn, cfg))   // aún no se ve: Inicio y el widget también cuentan
        clock.t = 2 * MIN; assertEquals(listOf(ScheduleTick(10 * MIN)), ctl.handle(Visible(true, keyguard = false), cfg))
        assertEquals(listOf(CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // R11 con «Esperar»: un Tick en cada vencimiento futuro deja el cambio pendiente; uno ya vencido no se programa (bucle).
    @Test fun tick_wait_atEachFutureDue_neverPast() {
        val clock = FakeClock(0); val ctl = EngineController(clock)
        val cfg = config(lock = plan(id = 1, interval = 5, wait = true), home = plan(id = 2, interval = 10, wait = true))
        ctl.handle(ScreenOn, cfg)
        assertEquals(listOf(ScheduleTick(5 * MIN)), ctl.handle(Visible(true, keyguard = true), cfg))
        clock.t = 5 * MIN; assertEquals(listOf(ScheduleTick(10 * MIN)), ctl.handle(Tick, cfg)); assertEquals(setOf(1L), ctl.pending)
        clock.t = 10 * MIN; assertEquals(listOf(CancelTick), ctl.handle(Tick, cfg)); assertEquals(setOf(1L, 2L), ctl.pending)
    }

    @Test fun singleItem_noTick_noAdvance() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, items = 1))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * MIN
        assertEquals(listOf(CancelTick), ctl.handle(Tick, cfg)); assertEquals(listOf(CancelTick), ctl.handle(Skip(setOf(HOME)), cfg))
    }

    // R12
    @Test fun colors_notifiedAtScreenOff() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * MIN
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE), ScheduleTick(20 * MIN)), ctl.handle(Tick, cfg))
        assertEquals(listOf(NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    @Test fun changeAtScreenOff_notifiesNow() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, wait = true))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); clock.t = 10 * MIN
        assertEquals(listOf(Advance(setOf(2L), animate = false, Transition.FADE), NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // R13: el bloqueo espera, pero ni ScreenOn (R3) ni la evaluación lo avanzan.
    @Test fun staticLock_advancesOnlyAtScreenOff_thenWrites() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1, wait = true), home = plan(id = 2, interval = 60), lockMode = LockMode.STATIC)
        ctl.handle(ScreenOn, cfg); ctl.handle(ScreenOff, cfg); clock.t = 10 * MIN   // ese primer ScreenOff ya escribió la foto fija
        for (e in listOf(ScreenOn, Visible(true, keyguard = false), Tick)) assertEquals(emptyList<Advance>(), ctl.handle(e, cfg).filterIsInstance<Advance>())
        assertEquals(setOf(1L), ctl.pending)
        assertEquals(listOf(Advance(setOf(1L), animate = false, Transition.FADE), WriteStaticLock, NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // R14: el temporizador cuenta desde ahora y no queda el último Advance «del futuro».
    @Test fun clockBackwards_resetsLastChange() {
        val clock = FakeClock(10 * MIN); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, last = 0))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg)   // vence: Advance a los 10 min
        clock.t = 0
        assertEquals(listOf(ResetClock(setOf(2L)), ScheduleTick(10 * MIN)), ctl.handle(Tick, config(home = plan(id = 2, last = 10 * MIN))))
        assertEquals(listOf(ScheduleTick(10 * MIN)), ctl.handle(Tick, config(home = plan(id = 2, last = 0))))   // tras repo.resetClock
    }

    // R15
    @Test fun staticLock_visibleWithKeyguard_countsAsHome() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1), home = plan(id = 2), lockMode = LockMode.STATIC)
        ctl.handle(ScreenOn, cfg); clock.t = 10 * MIN
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(Visible(true, keyguard = true), cfg).filterIsInstance<Advance>())
    }

    // Resolución 3: con la configuración vieja, ScreenOn y luego Visible no dan un segundo cambio.
    @Test fun staleConfig_screenOnThenVisible_singleChange() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(home = plan(id = 2, wait = true))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg); ctl.handle(ScreenOff, cfg); clock.t = 10 * MIN
        assertEquals(listOf(Advance(setOf(2L), animate = false, Transition.FADE)), ctl.handle(ScreenOn, cfg).filterIsInstance<Advance>())
        assertEquals(emptyList<Advance>(), ctl.handle(Visible(true, keyguard = false), cfg).filterIsInstance<Advance>()); assertEquals(emptySet<Long>(), ctl.pending)
        assertEquals(emptyList<Advance>(), ctl.handle(ScreenOff, cfg).filterIsInstance<Advance>())
    }

    // Resolución 13
    @Test fun doubleTap_afterUserPresent_withoutNewVisible() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(home = plan(id = 2))
        ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); ctl.handle(UserPresent, cfg)
        assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), ctl.handle(DoubleTap, cfg).filterIsInstance<Advance>())
    }

    // Resolución 15: la foto fija empieza desactualizada (el motor se crea con la pantalla apagada).
    @Test fun staticLock_firstScreenOff_writesWithoutDue() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1), home = plan(id = 2), lockMode = LockMode.STATIC)
        assertEquals(listOf(WriteStaticLock, CancelTick), ctl.handle(ScreenOff, cfg))
        ctl.handle(ScreenOn, cfg); assertEquals(listOf(CancelTick), ctl.handle(ScreenOff, cfg))
    }

    @Test fun staticLock_skipLock_advancesNow_writesAtScreenOff() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1), home = plan(id = 2), lockMode = LockMode.STATIC)
        ctl.handle(ScreenOff, cfg); ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = false), cfg)
        assertEquals(listOf(Advance(setOf(1L), animate = false, Transition.FADE)), ctl.handle(Skip(setOf(LOCK)), cfg).filterIsInstance<Advance>())
        assertEquals(listOf(WriteStaticLock, NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // Al desbloquear el bloqueo aún no vence (solo queda pedido); al apagar ya vence también: un único Advance.
    @Test fun staticLock_unlock_defersToScreenOff_singleAdvance() {
        val clock = FakeClock(0); val ctl = EngineController(clock); val cfg = config(lock = plan(id = 1, interval = 2), home = plan(id = 2, unlock = false), lockMode = LockMode.STATIC)
        ctl.handle(ScreenOff, cfg); ctl.handle(ScreenOn, cfg); ctl.handle(Visible(true, keyguard = true), cfg); clock.t = MIN
        assertEquals(emptyList<Advance>(), ctl.handle(UserPresent, cfg).filterIsInstance<Advance>()); assertEquals(setOf(1L), ctl.pending)
        clock.t = 2 * MIN
        assertEquals(listOf(Advance(setOf(1L), animate = false, Transition.FADE), WriteStaticLock, NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // Un bloqueo STATIC que se queda sin fotos se vuelve a escribir cuando las recupera, aunque sea una: así se quita su
    // NO_ITEMS y deja de verse la foto de antes.
    @Test fun staticLock_emptyThenRefilled_writesAgain() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1, items = 1), home = plan(id = 2), lockMode = LockMode.STATIC)
        assertEquals(listOf(WriteStaticLock, CancelTick), ctl.handle(ScreenOff, cfg))
        ctl.handle(ScreenOn, cfg); assertEquals(listOf(CancelTick), ctl.handle(ScreenOff, cfg.copy(lock = plan(id = 1, items = 0))))
        ctl.handle(ScreenOn, cfg); assertEquals(listOf(WriteStaticLock, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // Resolución 16
    @Test fun contentChanged_writesAndNotifiesAtScreenOff() {
        val ctl = EngineController(FakeClock(0)); val cfg = config(lock = plan(id = 1), home = plan(id = 2), lockMode = LockMode.STATIC)
        ctl.handle(ScreenOff, cfg); ctl.handle(ScreenOn, cfg); ctl.contentChanged()
        assertEquals(listOf(WriteStaticLock, NotifyColors, CancelTick), ctl.handle(ScreenOff, cfg))
    }

    // Resolución 6
    @Test fun doubleTap_whilePaused_advances() { assertEquals(listOf(Advance(setOf(2L), animate = true, Transition.FADE)), doubleTapAdvances(config(home = plan(id = 2), paused = true))) }
}
