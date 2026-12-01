package com.papercliff.app.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigatorTest {
    @Test fun go_then_back() { val n = AppNavigator(Route.Home); n.go(Route.Create()); assertTrue(n.back()); assertEquals(listOf(Route.Home), n.stack.value) }
    @Test fun tab_resetsStack() { val n = AppNavigator(Route.Home); n.go(Route.Create()); n.tab(Route.Settings); assertEquals(listOf(Route.Settings), n.stack.value) }
    @Test fun back_fromSettingsTab_goesHome_thenFalse() { val n = AppNavigator(Route.Home); n.tab(Route.Settings); assertTrue(n.back()); assertEquals(listOf(Route.Home), n.stack.value); assertFalse(n.back()) }
    @Test fun back_fromWelcome_returnsFalse_soOnboardingIsNotSkipped() { val n = AppNavigator(Route.Welcome); assertFalse(n.back()); assertEquals(listOf(Route.Welcome), n.stack.value) }
}
