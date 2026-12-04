package com.papercliff.app.ui.home

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.data.SettingsRepository
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.domain.ScreenAssignment.CarouselRef
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.engine.EngineProblem
import com.papercliff.app.engine.EngineStatus
import com.papercliff.app.testing.DemoState
import com.papercliff.app.testing.FakeClock
import com.papercliff.app.testing.FakeMediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    private lateinit var db: PaperCliffDb
    private lateinit var carousels: CarouselRepository
    private val clock = FakeClock(DemoState.now)
    private val hub = EngineHub()
    private val ticks = MutableStateFlow(0)
    private val storeScope = CoroutineScope(Job())
    private val media = FakeMediaRepository()
    private var wallpaperActive = true

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, PaperCliffDb::class.java).allowMainThreadQueries().build()
        carousels = CarouselRepository(db, media, Clock { clock.t })
    }

    @After fun tearDown() { Dispatchers.resetMain(); storeScope.coroutineContext[Job]?.cancel(); db.close() }

    /** Un modelo sobre una base de datos con [DemoState]; un recolector de fondo mantiene el reloj en marcha. */
    private suspend fun TestScope.vmWith(demo: DemoState): HomeViewModel {
        demo.seed(db, carousels)
        val file = File.createTempFile("settings", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = storeScope) { file })
        val res = ApplicationProvider.getApplicationContext<Context>().resources
        val vm = HomeViewModel(carousels, EditRepository(db), settings, hub, clock, res, { wallpaperActive }, ticks)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.state.first { it.hero != null }
        return vm
    }

    private fun tick() { ticks.value++ }

    @Test fun demo_matchesPrototype() = runTest {
        val s = vmWith(DemoState).state.value
        assertEquals("07:42", s.countdown)
        assertEquals("04 / 12", s.heroPos)
        assertEquals("Cada 10 min · aleatorio", s.rhythmLine)
        assertEquals("12 fondos · cada 10 min · aleatorio", s.carouselMeta)
        assertEquals(MediaKey("demo:1049"), s.hero)
        assertEquals(MediaKey("demo:16"), s.next)
    }

    @Test fun pause_freezesCountdown() = runTest {
        val vm = vmWith(DemoState)
        vm.togglePause()
        vm.state.first { it.live == LiveState.PAUSED }
        clock.t += 60_000; tick()
        val s = vm.state.value
        assertEquals("07:42", s.countdown)
        assertEquals(LiveState.PAUSED, s.live)
        assertEquals("En pausa", s.countdownLabel)
    }

    @Test fun pendingScreenOff_label() = runTest {
        val vm = vmWith(DemoState)
        clock.t += 600_000; tick()
        hub.publish(EngineStatus(active = true, pending = setOf(LOCK)))
        val s = vm.state.first { it.banner == Banner.PendingScreenOff }
        assertEquals("Al apagar la pantalla", s.countdown)
    }

    @Test fun pickCarousel_assignsCurrentTarget_andToasts() = runTest {
        val vm = vmWith(DemoState)
        vm.setTarget(HOME)
        vm.state.first { it.target == HOME }
        vm.pickCarousel(DemoState.CIUDAD)
        assertEquals("«Ciudad» rota ahora en inicio", vm.toasts.first())
        assertEquals(CarouselRef(DemoState.CIUDAD), carousels.observeAssignments().first()[HOME])
    }

    @Test fun heroDoubleTap_disabled_hints() = runTest {
        val vm = vmWith(DemoState)
        vm.toggleTrigger(TriggerKind.DOUBLE_TAP)
        vm.state.first { !it.chips.doubleTap }
        vm.heroDoubleTap()
        assertEquals("Activa «Doble toque» para cambiar así", vm.toasts.first())
    }

    @Test fun noItems_showsReason() = runTest {
        val vm = vmWith(DemoState)
        hub.publish(EngineStatus(active = true, problems = mapOf(LOCK to EngineProblem.NO_ITEMS)))
        assertEquals(Banner.NoItems("Costa al amanecer"), vm.state.first { it.banner != null }.banner)
    }

    // Cada pestaña enseña el problema de su pantalla: el inicio sin fotos no se atribuye al carrusel del bloqueo.
    @Test fun noItems_onlyOnItsTab() = runTest {
        val vm = vmWith(DemoState)
        hub.publish(EngineStatus(active = true, problems = mapOf(HOME to EngineProblem.NO_ITEMS)))
        vm.setTarget(HOME)
        assertEquals(Banner.NoItems("Calma"), vm.state.first { it.target == HOME && it.banner != null }.banner)
        vm.setTarget(LOCK)
        assertEquals(null, vm.state.first { it.target == LOCK }.banner)
    }

    @Test fun noPermission_showsBanner() = runTest {
        val vm = vmWith(DemoState)
        hub.publish(EngineStatus(active = true, problems = mapOf(LOCK to EngineProblem.NO_PERMISSION, HOME to EngineProblem.NO_PERMISSION)))
        assertEquals(Banner.NoPermission, vm.state.first { it.banner != null }.banner)
    }

    @Test fun toggleTrigger_withoutPermission_toastsInsteadOfCrashing() = runTest {
        val vm = vmWith(DemoState)
        carousels.save(DemoState.carousels[0].copy(album = AlbumRef.Favorites))
        vm.state.first { it.hero == null } // el álbum (vacío) ya llegó al modelo
        media.itemsError = SecurityException("sin permiso")
        vm.toggleTrigger(TriggerKind.CHARGE)
        assertEquals("Paper Cliff no puede ver tus fotos", vm.toasts.first())
    }

    @Test fun pickCarousel_withoutPermission_toastsInsteadOfCrashing() = runTest {
        val vm = vmWith(DemoState)
        carousels.save(DemoState.carousels[2].copy(album = AlbumRef.Favorites))
        media.itemsError = SecurityException("sin permiso")
        vm.pickCarousel(DemoState.CIUDAD)
        assertEquals("Paper Cliff no puede ver tus fotos", vm.toasts.first())
        assertEquals(CarouselRef(DemoState.CALMA), carousels.observeAssignments().first()[HOME])
    }

    // Un fallo que no es de permiso (la base de datos, un repositorio) no cierra la app, que es también el fondo.
    @Test fun pickCarousel_unexpectedError_toastsInsteadOfCrashing() = runTest {
        val vm = vmWith(DemoState)
        carousels.save(DemoState.carousels[2].copy(album = AlbumRef.Favorites))
        media.itemsError = IllegalStateException("fallo del repositorio")
        vm.pickCarousel(DemoState.CIUDAD)
        assertEquals("Algo salió mal. Vuelve a intentarlo.", vm.toasts.first())
        assertEquals(CarouselRef(DemoState.CALMA), carousels.observeAssignments().first()[HOME])
    }

    @Test fun notActive_showsBanner() = runTest {
        val vm = vmWith(DemoState)
        wallpaperActive = false
        vm.onResume()
        assertEquals(Banner.NotActive, vm.state.first { it.banner != null }.banner)
    }
}
