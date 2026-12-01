package com.papercliff.app.engine

import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Transition

/** Quién muestra el bloqueo: el propio motor (ANIMATED) o una foto fija escrita al apagar la pantalla (STATIC, plan B). */
enum class LockMode { ANIMATED, STATIC }

/** Lo que el controlador necesita del carrusel de una pantalla. */
data class ScreenPlan(val carouselId: Long, val rhythm: Rhythm, val lastChangeAt: Long, val itemCount: Int)

data class EngineConfig(
    val lock: ScreenPlan?,
    val home: ScreenPlan?,
    val paused: Boolean,
    val masterDoubleTap: Boolean,
    val masterScreenOffOnly: Boolean,
    val lowBatteryPause: Boolean,
    val lowBatteryThreshold: Int,
    val lockMode: LockMode,
)

sealed interface EngineEvent {
    data object ScreenOn : EngineEvent
    data object ScreenOff : EngineEvent
    data class Visible(val visible: Boolean, val keyguard: Boolean) : EngineEvent
    data object UserPresent : EngineEvent
    data object PowerConnected : EngineEvent
    data object DoubleTap : EngineEvent
    /** «Evaluar ahora»: lo envía el temporizador y también el motor al recargar la configuración. */
    data object Tick : EngineEvent
    data class Skip(val screens: Set<Screen>) : EngineEvent
    data class Battery(val pct: Int, val charging: Boolean) : EngineEvent
}

sealed interface EngineAction {
    data class Advance(val carouselIds: Set<Long>, val animate: Boolean, val transition: Transition) : EngineAction
    /** [atMillis] es tiempo de reloj (`Clock.now()`), no `uptimeMillis`. */
    data class ScheduleTick(val atMillis: Long) : EngineAction
    data object CancelTick : EngineAction
    data object NotifyColors : EngineAction
    data object WriteStaticLock : EngineAction
    data class ResetClock(val carouselIds: Set<Long>) : EngineAction
    data class BatteryPaused(val paused: Boolean) : EngineAction
}
