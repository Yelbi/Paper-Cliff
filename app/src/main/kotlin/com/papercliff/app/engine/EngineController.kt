package com.papercliff.app.engine

import com.papercliff.app.core.Clock
import com.papercliff.app.domain.Screen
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
import com.papercliff.app.engine.EngineEvent.UserPresent
import com.papercliff.app.engine.EngineEvent.Visible

/**
 * Decide cuándo cambia cada pantalla (sin Android): reglas R1–R15 de la Tarea 11 y sus resoluciones.
 * El motor le pasa cada suceso con la configuración actual y ejecuta las acciones en el orden recibido.
 */
class EngineController(private val clock: Clock) {
    private var screenOn: Boolean? = null   // null hasta el primer ScreenOn o ScreenOff, que nunca cuenta como repetido
    private var visible = false
    private var keyguard = false
    private var battery: Battery? = null
    private var batteryPaused = false
    // Último Advance emitido por carrusel: la configuración se actualiza después y llegan sucesos con la vieja.
    private val advancedAt = mutableMapOf<Long, Long>()
    private var lockRequest: Long? = null   // bloqueo STATIC que el desbloqueo o el cargador dejan para ScreenOff
    private var staleLock = true            // la foto fija del bloqueo no muestra la foto actual de su carrusel
    private var colorsPending = false
    private var lockKey: Pair<LockMode, Long?>? = null

    /** Carruseles con un cambio decidido pero aplazado: hasta que se vean o hasta ScreenOff. */
    var pending: Set<Long> = emptySet()
        private set

    /** La edición o la foto pudo cambiar sin un Advance (al recargar): toca reescribir la foto fija y avisar de los colores. */
    fun contentChanged() {
        staleLock = true
        colorsPending = true
    }

    fun handle(e: EngineEvent, c: EngineConfig): List<EngineAction> {
        val now = clock.now()
        val wasOn = screenOn
        when (e) {
            ScreenOn -> screenOn = true
            ScreenOff -> { screenOn = false; visible = false }
            is Visible -> { visible = e.visible; keyguard = e.keyguard }
            UserPresent -> keyguard = false   // en el POCO no llega otro Visible al desbloquear
            is Battery -> battery = e
            else -> Unit
        }
        val repeated = (e == ScreenOn || e == ScreenOff) && screenOn == wasOn
        val on = screenOn == true

        val key = c.lockMode to c.lock?.carouselId
        if (key != lockKey) { lockKey = key; staleLock = true }
        if (c.lock?.itemCount == 0) staleLock = true   // sin fotos no se escribe: cuando vuelva a tenerlas, toca escribirla
        // El bloqueo STATIC con carrusel propio; si comparte el del inicio, avanza con él.
        val staticLock = c.lock?.carouselId?.takeIf { c.lockMode == LockMode.STATIC && it != c.home?.carouselId }
        if (lockRequest != staticLock) lockRequest = null

        val lowBattery = battery?.let { c.lowBatteryPause && !it.charging && it.pct < c.lowBatteryThreshold } == true
        val blocked = c.paused || lowBattery
        val plans = listOfNotNull(c.home, c.lock).distinctBy { it.carouselId }
        val reset = plans.filter { now < it.lastChangeAt - 60_000 }.map { it.carouselId }.toSet()   // R14
        advancedAt -= reset
        fun last(p: ScreenPlan) = if (p.carouselId in reset) now else maxOf(p.lastChangeAt, advancedAt[p.carouselId] ?: p.lastChangeAt)
        fun interval(p: ScreenPlan) = p.rhythm.intervalMin * 60_000L
        fun auto(p: ScreenPlan) = p.itemCount > 1 && !blocked
        fun due(p: ScreenPlan) = auto(p) && p.carouselId !in reset && now - last(p) >= interval(p)
        fun waits(p: ScreenPlan) = p.rhythm.triggers.waitScreenOff || c.masterScreenOffOnly
        fun plan(s: Screen) = if (s == Screen.HOME) c.home else c.lock

        val shownScreen = when {
            !on || !visible -> null
            c.lockMode == LockMode.STATIC || !keyguard -> Screen.HOME   // R15
            else -> Screen.LOCK
        }
        val shownId = shownScreen?.let(::plan)?.carouselId
        val animated = mutableSetOf<Long>()
        val silent = mutableSetOf<Long>()
        fun advance(p: ScreenPlan?) {
            if (p != null && p.itemCount > 1) (if (p.carouselId == shownId) animated else silent) += p.carouselId
        }
        // R5 y R7: con la pantalla encendida, el bloqueo STATIC no avanza en el acto, queda pedido para ScreenOff.
        fun trigger(p: ScreenPlan) {
            if (p.carouselId == staticLock && on) lockRequest = p.carouselId else advance(p)
        }

        if (!repeated) when (e) {
            // R3 solo si la pantalla venía apagada: al crear el motor (null) puede llevar rato encendida y a la vista.
            ScreenOn -> if (wasOn == false) plans.filter { due(it) && waits(it) && it.carouselId != staticLock }.forEach { silent += it.carouselId }
            ScreenOff -> {
                plans.filter(::due).forEach(::advance)
                if (lockRequest != null && !blocked) advance(c.lock)
                lockRequest = null
            }
            UserPresent -> plans.filter { auto(it) && it.rhythm.triggers.unlock && now - last(it) >= 60_000 }.forEach(::trigger)   // R5
            PowerConnected -> plans.filter { auto(it) && it.rhythm.triggers.charge }.forEach(::trigger)   // R7
            DoubleTap -> if (on && visible && !keyguard && c.masterDoubleTap && c.home?.rhythm?.triggers?.doubleTap == true) advance(c.home)   // R6
            is Skip -> e.screens.forEach { advance(plan(it)) }   // R8
            else -> Unit
        }
        // Evaluación general.
        if (on && !repeated) for (p in plans) {
            val id = p.carouselId
            if (id in animated || id in silent || id == staticLock || !due(p)) continue
            if (id == shownId) { if (!waits(p)) animated += id }   // R1; con espera queda pendiente (R2)
            else if (c.lockMode == LockMode.ANIMATED && shownScreen == Screen.HOME && id == c.lock?.carouselId) silent += id   // R4
        }

        val moved = animated + silent
        for (id in moved) advancedAt[id] = now
        val out = mutableListOf<EngineAction>()
        if (reset.isNotEmpty()) out += ResetClock(reset)
        if (lowBattery != batteryPaused) { batteryPaused = lowBattery; out += BatteryPaused(lowBattery) }
        for ((ids, animate) in listOf(animated to true, silent to false)) {
            if (ids.isNotEmpty()) out += Advance(ids, animate, plans.first { it.carouselId in ids }.rhythm.transition)
        }
        val lockMoved = c.lock != null && c.lock.carouselId in moved
        if (!on && (moved.isNotEmpty() || e == ScreenOff && !repeated)) {   // momento ScreenOff (R12, R13)
            if (c.lockMode == LockMode.STATIC && c.lock != null && c.lock.itemCount > 0 && (lockMoved || staleLock)) { out += WriteStaticLock; staleLock = false }
            if (moved.isNotEmpty() || colorsPending) { out += NotifyColors; colorsPending = false }
        } else if (moved.isNotEmpty()) {
            colorsPending = true
            if (lockMoved) staleLock = true
        }
        pending = plans.filter(::due).map { it.carouselId }.toSet() + listOfNotNull(lockRequest)
        // R11: con la pantalla encendida, en el próximo vencimiento futuro de cualquier plan, para que el cambio pendiente
        // (y el widget) se vea a su hora aunque espere o no se vea. Nunca en uno ya vencido: sería un bucle.
        val next = if (on) plans.filter(::auto).map { last(it) + interval(it) }.filter { it > now }.minOrNull() else null
        out += if (next != null) ScheduleTick(next) else CancelTick
        return out
    }
}
