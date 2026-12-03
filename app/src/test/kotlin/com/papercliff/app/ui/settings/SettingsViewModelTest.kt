package com.papercliff.app.ui.settings

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.battery.UsageMeter
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.LockScreenMode
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.data.SettingsRepository
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.engine.EngineListener
import com.papercliff.app.testing.DemoState
import com.papercliff.app.testing.FakeClock
import com.papercliff.app.testing.FakeMediaRepository
import com.papercliff.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

private class FakeSystem : SettingsSystem {
    var perms = PermState(photos = true, wallpaper = true, notifications = false)
    var pinned = true
    var tile = TileResult.ADDED
    val clears = AtomicInteger()
    override fun permissions() = perms
    override fun clearStaticLock() { clears.incrementAndGet() }
    override fun pinWidget() = pinned
    override fun requestTile(onResult: (TileResult) -> Unit) = onResult(tile)
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {
    private lateinit var db: PaperCliffDb
    private lateinit var settings: SettingsRepository
    private lateinit var vm: SettingsViewModel
    private val storeScope = CoroutineScope(Job())
    private val clock = FakeClock(DemoState.now)
    private val hub = EngineHub()
    private val system = FakeSystem()
    private val reloadCount = AtomicInteger()
    private val reloads get() = reloadCount.get()

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        hub.attach(object : EngineListener {
            override fun onSkip(screens: Set<Screen>) = Unit
            override fun onReload() { reloadCount.incrementAndGet() }
        })
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, PaperCliffDb::class.java).allowMainThreadQueries().build()
        val file = File.createTempFile("settings", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = storeScope) { file })
        vm = SettingsViewModel(
            settings, CarouselRepository(db, FakeMediaRepository(), Clock { clock.t }), UsageMeter(db.usage(), clock, { 0 }, { 1 }),
            hub, clock, ctx.resources, system, MutableStateFlow(0),
        )
    }

    @After fun tearDown() { Dispatchers.resetMain(); storeScope.coroutineContext[Job]?.cancel(); db.close() }

    /** El modelo guarda en el hilo del DataStore: se espera (en tiempo real) a que pase lo que se comprueba. */
    private suspend fun eventually(what: String, cond: () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(5_000) { while (!cond()) delay(10) }
    }

    private suspend fun TestScope.ui(): SettingsUi {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.ui.collect {} }
        return vm.ui.first { it.threshold > 0 && it.perms.isNotEmpty() }
    }

    @Test fun lowBatteryDesc() = runTest {
        ui()
        assertEquals("Por debajo del 20 %", vm.ui.value.lowDesc)
        vm.toggleLowBattery()
        vm.ui.first { !it.lowOn }
        assertEquals("El carrusel sigue con cualquier nivel", vm.ui.value.lowDesc)
    }

    @Test fun lockMode_persistsAndReloadsEngine() = runTest {
        vm.setLockMode(LockScreenMode.STATIC)
        eventually("reload") { reloads == 1 }
        assertEquals(LockScreenMode.STATIC, settings.settings.first().lockScreenMode)
        assertEquals(0, system.clears.get())
    }

    @Test fun lockMode_animatedByHandClearsStaticPhoto() = runTest {
        vm.setLockMode(LockScreenMode.ANIMATED)
        eventually("reload") { reloads == 1 }
        assertEquals(1, system.clears.get())
        vm.setLockMode(LockScreenMode.AUTO)
        eventually("reload") { reloads == 2 }
        assertEquals(1, system.clears.get())
    }

    @Test fun engineSettings_reloadEngine() = runTest {
        vm.setThreshold(30); eventually("1") { reloads == 1 }
        vm.toggleScreenOffOnly(); eventually("2") { reloads == 2 }
        vm.toggleDoubleTap(); eventually("3") { reloads == 3 }
        vm.toggleLowBattery(); eventually("4") { reloads == 4 }
        val s = settings.settings.first()
        assertEquals(30, s.lowBatteryThreshold)
        assertFalse(s.masterScreenOffOnly); assertFalse(s.masterDoubleTap); assertFalse(s.lowBatteryPause)
    }

    @Test fun theme_persists() = runTest {
        vm.setTheme(ThemeMode.DARK)
        settings.settings.first { it.themeMode == ThemeMode.DARK }
        assertEquals(ThemeMode.DARK, settings.settings.first().themeMode)
        assertEquals(0, reloads)
    }

    @Test fun permissions_rows() = runTest {
        val p = ui().perms
        assertEquals(listOf("Fotos y videos" to "Permitido", "Fondo animado" to "Activo", "Notificaciones" to "Permitir"), p.map { it.label to it.value })
        assertEquals(listOf(true, true, false), p.map { it.granted })
    }

    @Test fun savingBanner_likeHome() = runTest {
        assertTrue(ui().saver)
        vm.toggleLowBattery(); vm.toggleScreenOffOnly()
        assertFalse(vm.ui.first { !it.saver }.saver)
    }

    @Test fun bars_24_withCurrentLast_andNoUsageIsFlat() = runTest {
        val u = ui()
        assertEquals(24, u.bars.size)
        assertTrue(u.bars.all { it.heightDp == 6 })
        assertEquals(listOf(false), u.bars.dropLast(1).map { it.current }.distinct())
        assertTrue(u.bars.last().current)
        assertEquals(listOf("10:00", "16:00", "22:00", "04:00", "Ahora"), u.hourLabels)
        assertEquals("≈ 0,0 %", u.dayPct)
    }

    @Test fun widgetFallbacks_toast() = runTest {
        val toasts = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.toasts.collect { toasts += it } }
        system.pinned = false; vm.addWidget()
        system.tile = TileResult.UNAVAILABLE; vm.addTile()
        system.tile = TileResult.ADDED; vm.addTile()
        system.tile = TileResult.DECLINED; vm.addTile()
        assertEquals(
            listOf("Mantén pulsado el inicio y elige Widgets › Paper Cliff", "Abre Ajustes rápidos, pulsa editar y arrastra «Cambiar fondo»", "«Cambiar fondo» añadido a Ajustes rápidos"),
            toasts,
        )
    }

    @Test fun widgetMock_followsLockCarousel() = runTest {
        DemoState.seed(db, CarouselRepository(db, FakeMediaRepository(), Clock { clock.t }))
        val u = vm.ui.first { it.widgetCarousel.isNotEmpty() }
        assertEquals("Costa al amanecer", u.widgetCarousel)
        assertEquals(MediaKey("demo:1049"), u.widgetImage)
        assertEquals("07:42", u.countdown)
    }
}
