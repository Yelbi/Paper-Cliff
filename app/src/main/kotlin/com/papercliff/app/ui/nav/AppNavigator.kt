package com.papercliff.app.ui.nav

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AppNavigator(start: Route) {
    private val _stack = MutableStateFlow(listOf(start))
    val stack: StateFlow<List<Route>> = _stack

    fun go(r: Route) { _stack.value += r }

    fun tab(r: Route) { _stack.value = listOf(r) }

    fun replaceAll(r: Route) = tab(r)

    /** `false` si la actividad debe cerrarse: en Inicio o en una pantalla que no es pestaña (Bienvenida, Incompatible). */
    fun back(): Boolean {
        val s = _stack.value
        when {
            s.size > 1 -> _stack.value = s.dropLast(1)
            s.single() != Route.Home && s.single() in TabRoutes -> _stack.value = listOf(Route.Home)
            else -> return false
        }
        return true
    }
}
