package com.papercliff.app.battery

import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryModelTest {
    @Test fun estimate_usesK() { assertEquals(2.0 * BatteryModel.K_PCT_PER_CPU_SECOND, BatteryModel.estimatePct(2000), 1e-12) }
    @Test fun screenMinutes() { assertEquals(4, BatteryModel.screenMinutes(4 * BatteryModel.P_PCT_PER_SCREEN_MINUTE)) }
    @Test fun dayPct_sumsTheHours() {
        val hours = listOf(HourUsage(0, 1000, 1), HourUsage(1, 3000, 0))
        assertEquals(4.0 * BatteryModel.K_PCT_PER_CPU_SECOND, BatteryModel.dayPct(hours), 1e-12)
    }
}
