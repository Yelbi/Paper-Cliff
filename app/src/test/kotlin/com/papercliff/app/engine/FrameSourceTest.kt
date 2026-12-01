package com.papercliff.app.engine

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.domain.Target
import com.papercliff.app.render.SrcRect
import com.papercliff.app.render.visibleSourceRect
import com.papercliff.app.testing.FakeMediaRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FrameSourceTest {
    private lateinit var db: PaperCliffDb
    private lateinit var repo: CarouselRepository
    private lateinit var edits: EditRepository
    private val items = List(3) { MediaKey("m${it + 1}") }
    private var id = 0L

    @Before fun setUp() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, PaperCliffDb::class.java).allowMainThreadQueries().build()
        repo = CarouselRepository(db, FakeMediaRepository(), Clock { 1_000L })
        edits = EditRepository(db)
        id = repo.save(Carousel(name = "A", rhythm = Rhythm(order = Order.IN_ORDER), items = items))
        repo.assign(id, Target.BOTH)
    }

    @After fun tearDown() { db.close() }

    private fun source(images: ImageSource) = FrameSource(repo, edits, images, BlurCache())

    /** Un cargador que apunta la región que decodificaría una foto de [PHOTO]×[PHOTO], como el real con su cabecera. */
    private fun recording(regions: MutableList<SrcRect>) = source { _, w, h, region ->
        regions += region(PHOTO, PHOTO)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    }

    @Test fun loadFailure_dropsAndShowsNext() = runTest {
        repo.advance(id) // actual = m2
        val source = source { m, w, h, _ ->
            if (m == MediaKey("m2")) null else Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
        val f = source.current(LOCK, 100, 200, false)
        assertEquals(MediaKey("m3"), f!!.media)
        assertFalse(MediaKey("m2") in repo.get(id)!!.items)
    }

    @Test fun allMissing_isNull() = runTest {
        assertNull(source { _, _, _, _ -> null }.current(LOCK, 100, 200, false))
    }

    /** Se decodifica solo la parte visible: si cambia el encuadre (y la app recarga), otra vez, con la región nueva. */
    @Test fun framingChange_decodesAgain() = runTest {
        val regions = mutableListOf<SrcRect>()
        val source = recording(regions)
        source.current(LOCK, 100, 200, false)
        source.current(LOCK, 100, 200, false) // mismo encuadre: la de antes
        edits.put(items[0], Edit(zoomPct = 150, panX = 0f))
        source.current(LOCK, 100, 200, false)
        assertEquals(2, regions.size)
        assertEquals(visibleSourceRect(PHOTO, PHOTO, 100, 200, 150, 0f, 50f, false), regions[1])
    }

    /** La siguiente se prepara con su propia edición, y el cambio la usa sin decodificar otra vez. */
    @Test fun preloadNext_usesItsOwnEdit() = runTest {
        val regions = mutableListOf<SrcRect>()
        val source = recording(regions)
        edits.put(items[1], Edit(zoomPct = 200))
        source.preloadNext(LOCK, 100, 200)
        repo.advance(id)
        assertEquals(MediaKey("m2"), source.current(LOCK, 100, 200, false)!!.media)
        val zoomed = visibleSourceRect(PHOTO, PHOTO, 100, 200, 200, 50f, 50f, false)
        assertEquals(listOf(zoomed), regions) // una sola carga, con el zoom de m2
    }

    /** Sin permiso (ruling de la Tarea 9) la excepción sale y el carrusel queda entero: nunca se vacía por un permiso. */
    @Test fun noPermission_throwsAndKeepsItems() = runTest {
        val source = source { _, _, _, _ -> throw SecurityException("sin permiso de fotos") }
        try {
            source.current(LOCK, 100, 200, false)
            fail("se esperaba SecurityException")
        } catch (e: SecurityException) {
            // la deja salir para que el motor publique NO_PERMISSION
        }
        assertEquals(items, repo.get(id)!!.items)
    }

    private companion object {
        const val PHOTO = 1000
    }
}
