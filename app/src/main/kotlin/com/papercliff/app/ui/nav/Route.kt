package com.papercliff.app.ui.nav

import com.papercliff.app.domain.MediaKey

sealed interface Route {
    data object Home : Route
    data object Explore : Route
    data object Schedule : Route
    data object Settings : Route
    data object Welcome : Route
    data object Perms : Route
    data object Start : Route
    data object Incompatible : Route
    data object Credits : Route
    data class Create(val editId: Long? = null, val preselected: List<MediaKey> = emptyList()) : Route
    data class Preview(val media: MediaKey, val from: Route) : Route
}

val TabRoutes: Set<Route> = setOf(Route.Home, Route.Explore, Route.Schedule, Route.Settings)
