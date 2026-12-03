package com.papercliff.app.battery

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.testing.FakeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class UsageMeterTest {
    private lateinit var db: PaperCliffDb
    private val clock = FakeClock(LocalDateTime.of(2025, 11, 27, 9, 41).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    private var cpu = 0L
    private var procStart = 1L
    private lateinit var meter: UsageMeter

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PaperCliffDb::class.java).allowMainThreadQueries().build()
        meter = UsageMeter(db.usage(), clock, { cpu }, { procStart })
    }

    @After fun tearDown() { db.close() }

    private suspend fun hours() = db.usage().since(0).first()

    @Test fun delta_addedToCurrentHour() = runTest { cpu = 1000; meter.sample(); cpu = 1500; meter.sample(); assertEquals(500, hours().last().cpuMs) }

    @Test fun processRestart_countsFromZero() = runTest {
        cpu = 9000; meter.sample(); procStart = 77; cpu = 300; meter.sample()
        assertEquals(300, hours().last().cpuMs)
    }

    @Test fun changes_counted() = runTest { meter.onChange(); meter.onChange(); assertEquals(2, hours().last().changes) }

    @Test fun deltas_goToTheHourTheyHappenIn() = runTest {
        cpu = 0; meter.sample(); cpu = 100; meter.sample()
        clock.t += 3_600_000; cpu = 250; meter.sample()
        assertEquals(listOf(100L, 150L), hours().map { it.cpuMs })
    }

    @Test fun last24h_dropsOlderHours() = runTest {
        cpu = 0; meter.sample(); cpu = 100; meter.sample()
        clock.t += 25 * 3_600_000; cpu = 300; meter.sample()
        assertEquals(listOf(200L), meter.last24h().first().map { it.cpuMs })
    }
}
