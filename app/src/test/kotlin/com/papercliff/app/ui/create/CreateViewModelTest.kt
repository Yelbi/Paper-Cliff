package com.papercliff.app.ui.create

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.Target
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.testing.FakeMediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class CreateViewModelTest {
    private lateinit var db: PaperCliffDb
    private lateinit var carousels: CarouselRepository
    private val viajes = AlbumRef.Bucket(1, "Viajes")
    private val albumItems = (1..18).map { MediaKey("p:$it") }
    private val k1 = albumItems[0]
    private val k2 = albumItems[1]
    private val k3 = albumItems[2]
    private val media = FakeMediaRepository(mutableMapOf(viajes to albumItems))
    private val hub = EngineHub()
    private lateinit var vm: CreateViewModel
    private val res get() = ApplicationProvider.getApplicationContext<Context>().resources

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PaperCliffDb::class.java).allowMainThreadQueries().build()
        carousels = CarouselRepository(db, media, Clock { 0L })
        vm = newVm()
    }

    @After fun tearDown() { Dispatchers.resetMain(); db.close() }

    private fun newVm(editId: Long? = null) = CreateViewModel(editId, emptyList(), media, carousels, hub, res)

    private fun select(n: Int) = albumItems.take(n).forEach(vm::toggle)

    private fun goTo(step: Int, v: CreateViewModel = vm) { while (v.ui.value.step < step) v.next() }

    @Test fun selection_numbersInTapOrder() { vm.toggle(k3); vm.toggle(k1); assertEquals(listOf(k3, k1), vm.ui.value.selection) }

    @Test fun wholeAlbum_thenTap_keepsRest() {
        vm.pickAlbum(viajes); vm.toggleWholeAlbum(); vm.toggle(k2)
        assertFalse(vm.ui.value.wholeAlbum)
        assertEquals(albumItems - k2, vm.ui.value.selection)
    }

    @Test fun next_disabledWithZero() { assertFalse(vm.ui.value.nextEnabled) }

    @Test fun texts_step2() { select(1); goTo(2); assertEquals("Ritmo", vm.ui.value.title); assertEquals("Cada 10 min", vm.ui.value.footNote) }

    @Test fun summary_step3() {
        select(8); goTo(3)
        assertEquals("8 fondos · cada 10 min · aleatorio", vm.ui.value.summary)
        assertEquals("Crear y aplicar", vm.ui.value.nextLabel)
    }

    @Test fun defaults_matchSpec() = runTest {
        carousels.assignScreen(Screen.HOME, carousels.save(Carousel(name = "Calma", items = listOf(k1, k2))))
        val v = newVm()
        v.ui.first { it.homeCarouselName != null }
        assertEquals(Rhythm(), v.ui.value.rhythm); assertEquals(Target.DISTINCT, v.ui.value.target)
    }

    // Ruling 4: sin carrusel en el inicio, «Uno distinto en cada una» lo dejaría sin fondo; el nuevo va a las dos.
    @Test fun defaultTarget_withoutHomeCarousel_isBoth() = runTest {
        assertEquals(Target.BOTH, vm.ui.first { it.target != Target.DISTINCT }.target)
    }

    @Test fun defaultName() {
        vm.pickAlbum(viajes); vm.toggleWholeAlbum()
        assertEquals("Viajes", vm.ui.value.name)
        assertEquals("Nuevo carrusel", newVm().ui.value.name)
    }

    @Test fun finish_new_toast() = runTest {
        select(3); goTo(3); vm.setName("Viajes 2026"); vm.next()
        assertEquals("«Viajes 2026» aplicado · primer cambio en 10 min", vm.done.first())
    }

    // Un fallo inesperado al guardar: el aviso genérico, y «Crear y aplicar» sigue activo para volver a intentarlo.
    @Test fun finish_unexpectedError_toastsAndAllowsRetry() = runTest {
        vm.pickAlbum(viajes); vm.toggleWholeAlbum(); goTo(3)
        media.itemsError = IllegalStateException("fallo del repositorio")
        vm.next()
        assertEquals("Algo salió mal. Vuelve a intentarlo.", vm.toasts.first())
        assertTrue(vm.ui.value.nextEnabled)
    }

    @Test fun edit_startsAtStep2_andToastsUpdated() = runTest {
        val id = carousels.save(Carousel(name = "Costa al amanecer", items = listOf(k1, k2, k3)))
        val e = newVm(id)
        e.ui.first { it.selection.isNotEmpty() }
        assertEquals(2, e.ui.value.step)
        assertEquals("Editar · Costa al amanecer", e.ui.value.kicker)
        goTo(3, e); e.next()
        assertEquals("«Costa al amanecer» actualizado", e.done.first())
    }

    @Test fun edit_keepsSavedTarget_andDoesNotReassign() = runTest {
        val id = carousels.save(Carousel(name = "Costa", target = Target.LOCK_ONLY, items = listOf(k1, k2)))
        val e = newVm(id)
        e.ui.first { it.selection.isNotEmpty() }
        assertEquals(Target.LOCK_ONLY, e.ui.value.target)
        goTo(3, e); e.next(); e.done.first()
        assertEquals(ScreenAssignment.None, carousels.observeAssignments().first()[Screen.LOCK])
    }
}
