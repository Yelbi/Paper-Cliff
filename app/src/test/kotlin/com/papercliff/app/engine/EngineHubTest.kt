package com.papercliff.app.engine

import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EngineHubTest {
    @Test fun skip_reachesAttachedListener() { val hub = EngineHub(); var got: Set<Screen>? = null; hub.attach(object : EngineListener { override fun onSkip(screens: Set<Screen>) { got = screens }; override fun onReload() {} }); hub.skip(); assertEquals(setOf(LOCK, HOME), got) }
    @Test fun noEngine_statusInactive() { assertFalse(EngineHub().status.value.active) }
}
