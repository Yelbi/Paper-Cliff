package com.papercliff.app.engine

import com.papercliff.app.domain.Screen

/**
 * El problema de cada pantalla, que el motor publica en [EngineStatus.problems]. Cada cambio dice si se acaba de entrar
 * en el problema, para avisar una sola vez y no en cada recarga.
 */
class ScreenProblems {
    private val map = mutableMapOf<Screen, EngineProblem>()

    fun snapshot(): Map<Screen, EngineProblem> = map.toMap()

    /**
     * Se cargó, con permiso, la foto de [screen]: sin foto y con carrusel es NO_ITEMS. Sin carrusel (nada asignado o una
     * foto fija) no hay problema: es el fondo liso de siempre. True si entra en NO_ITEMS.
     */
    fun loaded(screen: Screen, hasCarousel: Boolean, hasPhoto: Boolean): Boolean {
        if (hasPhoto || !hasCarousel) {
            map -= screen
            return false
        }
        return map.put(screen, EngineProblem.NO_ITEMS) != EngineProblem.NO_ITEMS
    }

    /** Sin permiso de fotos en [screens]. True si entra en NO_PERMISSION: ninguna pantalla lo tenía ya. */
    fun noPermission(screens: Collection<Screen>): Boolean {
        val entered = screens.isNotEmpty() && EngineProblem.NO_PERMISSION !in map.values
        screens.forEach { map[it] = EngineProblem.NO_PERMISSION }
        return entered
    }
}
