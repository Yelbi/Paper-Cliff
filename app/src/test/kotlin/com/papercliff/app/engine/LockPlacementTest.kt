package com.papercliff.app.engine

import com.papercliff.app.data.LockScreenMode
import org.junit.Assert.assertEquals
import org.junit.Test

// Con API 34+ mandan los flags: en esas pruebas el id del bloqueo diría lo contrario.
class LockPlacementTest {
    @Test fun auto_api36_flagsHomeOnly_isStatic() { assertEquals(LockMode.STATIC, LockPlacement.resolve(LockScreenMode.AUTO, 36, 1, -1)) }
    @Test fun auto_api36_flagsBoth_isAnimated() { assertEquals(LockMode.ANIMATED, LockPlacement.resolve(LockScreenMode.AUTO, 36, 3, 46)) }
    @Test fun auto_api33_noSeparateLock_isAnimated() { assertEquals(LockMode.ANIMATED, LockPlacement.resolve(LockScreenMode.AUTO, 33, null, -1)) }
    @Test fun auto_api33_separateLock_isStatic() { assertEquals(LockMode.STATIC, LockPlacement.resolve(LockScreenMode.AUTO, 33, null, 46)) }
    @Test fun manual_overridesAuto() { assertEquals(LockMode.STATIC, LockPlacement.resolve(LockScreenMode.STATIC, 36, 3, -1)) }
}
