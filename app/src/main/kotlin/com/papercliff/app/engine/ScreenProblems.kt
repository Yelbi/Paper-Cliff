package com.papercliff.app.engine

import com.papercliff.app.domain.Screen

/**
 * Los problemas que el motor publica en [EngineStatus.problems]: NO_ITEMS es de cada pantalla, y NO_PERMISSION, de toda
 * la app (va a las dos, aunque solo se haya cargado una). Cada cambio dice si se acaba de entrar en el problema, para
 * avisar una sola vez y no en cada recarga.
 */
class ScreenProblems {
    private var noPermission = false
    private val noItems = mutableSetOf<Screen>()

    fun snapshot(): Map<Screen, EngineProblem> =
        if (noPermission) Screen.entries.associateWith { EngineProblem.NO_PERMISSION } else noItems.associateWith { EngineProblem.NO_ITEMS }

    /**
     * Se cargó sin fallo de permiso la foto de [screen]: sin foto y con carrusel es NO_ITEMS. Sin carrusel (nada asignado
     * o una foto fija) no hay problema: es el fondo liso de siempre. True si entra en NO_ITEMS. Quita NO_PERMISSION salvo
     * si la pantalla no tenía nada que leer, que no prueba que haya permiso.
     */
    fun loaded(screen: Screen, hasCarousel: Boolean, hasPhoto: Boolean): Boolean {
        if (hasCarousel || hasPhoto) noPermission = false
        if (hasPhoto || !hasCarousel) {
            noItems -= screen
            return false
        }
        return noItems.add(screen)
    }

    /**
     * Plan B (STATIC): el motor no dibuja el bloqueo y, con 0 fotos, tampoco escribe su foto fija (resolución 15), así
     * que nada carga su foto: su NO_ITEMS sale de su plan. Con carrusel y 0 fotos contadas, NO_ITEMS (true si entra);
     * sin carrusel, ninguno. Con fotos lo decide la escritura. Si no se pudieron contar ([counted] false, sin permiso),
     * ese 0 no dice nada. No toca NO_PERMISSION: una lista propia vacía no prueba que haya permiso.
     */
    fun staticLock(c: EngineConfig, counted: Boolean): Boolean {
        if (c.lockMode != LockMode.STATIC || !counted) return false
        if (c.lock == null) noItems -= Screen.LOCK
        return c.lock?.itemCount == 0 && noItems.add(Screen.LOCK)
    }

    /** Sin permiso de fotos. True si entra en NO_PERMISSION. */
    fun noPermission(): Boolean = !noPermission.also { noPermission = true }
}
