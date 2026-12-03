package com.papercliff.app.ui.preview

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.engine.EngineListener
import com.papercliff.app.testing.DemoState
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
class PreviewViewModelTest {
    private lateinit var db: PaperCliffDb
    private lateinit var carousels: CarouselRepository
    private lateinit var edits: EditRepository
    private val viajes = AlbumRef.Bucket(1, "Viajes")
    private val own = listOf(MediaKey("p:1"), MediaKey("p:2"))
    private val media = MediaKey("file:///imported/foto.jpg")
    private val hub = EngineHub()
    private val res get() = ApplicationProvider.getApplicationContext<Context>().resources
    private var costa = 0L

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PaperCliffDb::class.java).allowMainThreadQueries().build()
        carousels = CarouselRepository(db, FakeMediaRepository(mutableMapOf(viajes to own)), Clock { DemoState.now })
        edits = EditRepository(db)
    }

    @After fun tearDown() { Dispatchers.resetMain(); db.close() }

    /**
     * Bloqueo con «Costa al amanecer» (lista propia, o el álbum entero con [lockAlbum]) e inicio con «Calma» (con
     * «Desenfocar en el inicio» si [homeBlur]); espera a que el modelo los lea.
     */
    private suspend fun vm(lockAlbum: Boolean = false, homeBlur: Boolean = false): PreviewViewModel {
        costa = carousels.save(Carousel(name = "Costa al amanecer", items = own, album = if (lockAlbum) viajes else null))
        val calma = carousels.save(Carousel(name = "Calma", items = listOf(MediaKey("p:3")), blurOnHome = homeBlur))
        carousels.assignScreen(Screen.LOCK, costa)
        carousels.assignScreen(Screen.HOME, calma)
        val v = PreviewViewModel(media, carousels, edits, hub, Clock { DemoState.now }, res)
        v.ui.first { "Costa" in it.keepLabel }
        return v
    }

    @Test fun defaults() = runTest {
        val v = vm()
        assertEquals(PreviewTool.FILTERS, v.ui.value.tool)
        assertEquals("Amplía y arrastra la imagen para encuadrar.", v.ui.value.frameHint)
    }

    @Test fun loadsSavedEdit() = runTest {
        edits.put(media, Edit(FilterName.NOCHE, blurPx = 8))
        val v = vm()
        assertEquals(FilterName.NOCHE, v.ui.value.edit.filter)
        assertEquals(8, v.ui.value.edit.blurPx)
    }

    @Test fun pan_isClamped() = runTest {
        val v = vm()
        v.setZoom(150)
        v.pan(-5f, 0f)
        assertEquals(100f, v.ui.value.edit.panX)
        assertEquals("Arrastra la imagen para encuadrar.", v.ui.value.frameHint)
    }

    @Test fun apply_both_keep() = runTest {
        val v = vm()
        var reloads = 0
        hub.attach(object : EngineListener {
            override fun onSkip(screens: Set<Screen>) = Unit
            override fun onReload() { reloads++ }
        })
        assertEquals("Aplicado en bloqueo e inicio y añadido al carrusel", v.apply())
        assertTrue(media in carousels.get(costa)!!.items)
        assertEquals(1, reloads)
    }

    @Test fun apply_lock_temp() = runTest {
        val v = vm()
        v.setApplyTarget(ApplyTarget.LOCK)
        v.toggleKeep()
        assertEquals("Aplicado en la pantalla de bloqueo hasta el próximo cambio", v.apply())
        assertFalse(media in carousels.get(costa)!!.items)
    }

    @Test fun apply_savesDim() = runTest {
        val v = vm()
        v.setDim(30)
        v.apply()
        assertEquals(30, edits.get(media).dimPct)
    }

    /** En el inicio se ve el desenfoque del motor, al menos 12 px; los deslizadores siguen con la edición de la foto. */
    @Test fun homeMode_showsHomeBlur() = runTest {
        val v = vm(homeBlur = true)
        assertEquals(0, v.ui.value.spec.edit.blurPx)
        v.setMode(Screen.HOME)
        assertEquals(12, v.ui.value.spec.edit.blurPx)
        assertEquals(0, v.ui.value.edit.blurPx)
        v.setBlur(20)
        assertEquals(20, v.ui.value.spec.edit.blurPx)
    }

    @Test fun keep_disabledForWholeAlbumCarousel() = runTest {
        val v = vm(lockAlbum = true)
        assertEquals("Añadir también a «Costa al amanecer»", v.ui.value.keepLabel)
        assertFalse(v.ui.value.keepEnabled)
    }
}
