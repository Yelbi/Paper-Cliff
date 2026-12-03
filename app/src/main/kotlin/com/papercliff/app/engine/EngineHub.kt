package com.papercliff.app.engine

import com.papercliff.app.domain.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList

enum class EngineProblem { NO_ITEMS, NO_PERMISSION }

/** Lo que la app muestra del fondo animado. Sin motor, `active = false`. [problems]: el de cada pantalla que lo tiene. */
data class EngineStatus(
    val active: Boolean,
    val paused: Boolean = false,
    val batteryPaused: Boolean = false,
    val pending: Set<Screen> = emptySet(),
    val lockMode: LockMode = LockMode.ANIMATED,
    val problems: Map<Screen, EngineProblem> = emptyMap(),
)

interface EngineListener {
    fun onSkip(screens: Set<Screen>)
    fun onReload()
}

/**
 * Puente entre la app y el fondo animado, que viven en el mismo proceso: la app (y el widget y el mosaico) piden
 * cambios y recargas, y el motor publica su estado. Se puede llamar desde cualquier hilo.
 */
class EngineHub {
    private val listeners = CopyOnWriteArrayList<EngineListener>()
    private val _status = MutableStateFlow(EngineStatus(active = false))
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    fun skip(screens: Set<Screen> = setOf(Screen.LOCK, Screen.HOME)) = listeners.forEach { it.onSkip(screens) }

    /** Los datos cambiaron (carrusel, edición o ajustes): el motor los vuelve a leer y evalúa al momento. */
    fun reload() = listeners.forEach { it.onReload() }

    internal fun attach(l: EngineListener) { listeners += l }
    internal fun detach(l: EngineListener) { listeners -= l }
    internal fun publish(s: EngineStatus) { _status.value = s }
}
