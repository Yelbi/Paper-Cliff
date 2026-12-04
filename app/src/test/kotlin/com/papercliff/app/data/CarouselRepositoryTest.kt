package com.papercliff.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.core.Clock
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.RotationState
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.ScreenAssignment.CarouselRef
import com.papercliff.app.domain.ScreenAssignment.Fixed
import com.papercliff.app.domain.Target
import com.papercliff.app.testing.FakeMediaRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CarouselRepositoryTest {
    private lateinit var db: PaperCliffDb
    private lateinit var repo: CarouselRepository
    private val media = FakeMediaRepository()
    private val clock = Clock { 1_000L }
    private val inOrder = Rhythm(order = Order.IN_ORDER)

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, PaperCliffDb::class.java).allowMainThreadQueries().build()
        repo = CarouselRepository(db, media, clock)
    }

    @After fun tearDown() { db.close() }

    private fun keys(n: Int, prefix: String = "m") = List(n) { MediaKey("$prefix${it + 1}") }
    private suspend fun carousel(name: String, items: List<MediaKey>) =
        repo.save(Carousel(name = name, rhythm = inOrder, items = items))

    @Test fun save_thenObserve_keepsItemOrder() = runTest {
        val id = repo.save(Carousel(name = "Viajes", items = keys(3)))
        assertEquals(keys(3), repo.observeCarousels().first().single { it.id == id }.items)
    }

    @Test fun assign_both_setsBoth() = runTest {
        val id = carousel("A", keys(3, "a"))
        repo.assign(id, Target.BOTH)
        assertEquals(mapOf(LOCK to CarouselRef(id), HOME to CarouselRef(id)), repo.observeAssignments().first())
    }

    @Test fun assign_lockOnly_freezesHomeOnItsCurrentImage() = runTest {
        val a = carousel("A", keys(3, "a"))
        val b = carousel("B", keys(3, "b"))
        repo.assignScreen(HOME, b)
        repo.advance(b) // el inicio muestra b2
        repo.assign(a, Target.LOCK_ONLY)
        val m = repo.observeAssignments().first()
        assertEquals(CarouselRef(a), m[LOCK])
        assertEquals(Fixed(MediaKey("b2")), m[HOME])
    }

    @Test fun assign_homeOnly_freezesLockOnItsCurrentImage() = runTest {
        val a = carousel("A", keys(3, "a"))
        val b = carousel("B", keys(3, "b"))
        repo.assignScreen(LOCK, b)
        repo.assign(a, Target.HOME_ONLY)
        val m = repo.observeAssignments().first()
        assertEquals(Fixed(MediaKey("b1")), m[LOCK])
        assertEquals(CarouselRef(a), m[HOME])
    }

    @Test fun assign_distinct_keepsOtherHome() = runTest {
        val a = carousel("A", keys(3, "a"))
        val b = carousel("B", keys(3, "b"))
        repo.assignScreen(HOME, b)
        repo.assign(a, Target.DISTINCT)
        assertEquals(CarouselRef(b), repo.observeAssignments().first()[HOME])
        // Si el inicio usaba el mismo carrusel, se queda con su imagen actual.
        repo.assign(b, Target.BOTH)
        repo.assign(b, Target.DISTINCT)
        assertEquals(Fixed(MediaKey("b1")), repo.observeAssignments().first()[HOME])
    }

    @Test fun applyMedia_keep_insertsAfterCurrent_inBothScreens() = runTest {
        val a = carousel("A", keys(3, "a"))
        val b = carousel("B", keys(3, "b"))
        repo.assignScreen(LOCK, a)
        repo.assignScreen(HOME, b)
        val x = MediaKey("x")
        repo.applyMedia(x, setOf(LOCK, HOME), keep = true)
        assertEquals(x, repo.current(LOCK))
        assertEquals(x, repo.current(HOME))
        assertTrue(x in repo.get(a)!!.items)
        assertEquals(listOf("a1", "x", "a2", "a3"), repo.get(a)!!.items.map { it.value })
    }

    @Test fun applyMedia_noCarousel_assignsFixed() = runTest {
        val x = MediaKey("x")
        repo.applyMedia(x, setOf(LOCK), keep = true)
        assertEquals(Fixed(x), repo.observeAssignments().first()[LOCK])
    }

    @Test fun dropMissing_removesItem_keepsCurrentValid() = runTest {
        val id = carousel("A", keys(3))
        repo.assignScreen(LOCK, id)
        repo.advance(id) // m2
        assertEquals(MediaKey("m2"), repo.current(LOCK))
        repo.dropMissing(id, MediaKey("m2"))
        assertFalse(MediaKey("m2") in repo.get(id)!!.items)
        assertNotNull(repo.current(LOCK))
        assertEquals(MediaKey("m3"), repo.current(LOCK))
    }

    // Lo que la limpieza de imported/ no puede borrar: la lista de un carrusel, una foto fija y la rotación (la temporal).
    @Test fun mediaInUse_listsFixedAndRotation() = runTest {
        val a = carousel("A", keys(2, "a"))
        repo.assignScreen(LOCK, a)
        repo.applyMedia(MediaKey("t"), setOf(LOCK), keep = false)   // «solo hasta el próximo cambio»: solo en la rotación
        repo.assignFixed(HOME, MediaKey("f"))
        assertEquals(setOf("a1", "a2", "t", "f"), repo.mediaInUse().map { it.value }.toSet())
    }

    @Test fun delete_clearsAssignments() = runTest {
        val id = carousel("A", keys(2))
        repo.assign(id, Target.BOTH)
        repo.delete(id)
        assertEquals(ScreenAssignment.None, repo.observeAssignments().first()[LOCK])
        assertEquals(ScreenAssignment.None, repo.observeAssignments().first()[HOME])
        assertTrue(repo.observeRotations().first().isEmpty())
    }

    @Test fun rotation_survivesReopen() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val name = "reopen-test.db"
        ctx.deleteDatabase(name)
        val first = Room.databaseBuilder(ctx, PaperCliffDb::class.java, name).allowMainThreadQueries().build()
        val r1 = CarouselRepository(first, media, clock)
        val id = r1.save(Carousel(name = "A", rhythm = inOrder, items = keys(4)))
        r1.assignScreen(LOCK, id)
        r1.advance(id)
        r1.advance(id)
        val before = r1.current(LOCK)
        assertEquals(MediaKey("m3"), before)
        first.close()

        val second = Room.databaseBuilder(ctx, PaperCliffDb::class.java, name).allowMainThreadQueries().build()
        val reopened = CarouselRepository(second, media, clock)
        assertEquals(before, reopened.current(LOCK))
        second.close()
        ctx.deleteDatabase(name)
    }

    @Test fun album_carousel_resolvesThroughMedia() = runTest {
        val ref = AlbumRef.Bucket(7, "Playa")
        media.albumItems[ref] = keys(3, "p")
        val id = repo.save(Carousel(name = "Playa", rhythm = inOrder, album = ref))
        repo.assignScreen(LOCK, id)
        assertEquals(MediaKey("p1"), repo.current(LOCK))
        assertEquals(MediaKey("p2"), repo.advance(id))
        assertEquals(ref, repo.get(id)!!.album)
    }

    @Test fun advance_mediaThrows_leavesStateUnchanged() = runTest {
        val ref = AlbumRef.Bucket(7, "Playa")
        media.albumItems[ref] = keys(3, "p")
        val id = repo.save(Carousel(name = "Playa", rhythm = inOrder, album = ref))
        repo.assignScreen(LOCK, id)
        repo.advance(id) // p2
        val before = repo.observeRotations().first()
        media.itemsError = SecurityException("permiso revocado")
        try {
            repo.advance(id)
            org.junit.Assert.fail("debía propagar la excepción")
        } catch (e: SecurityException) {
            // esperado: se propaga desde fuera de la transacción
        }
        media.itemsError = null
        assertEquals(before, repo.observeRotations().first())
        assertEquals(MediaKey("p2"), repo.current(LOCK))
    }

    @Test fun mediaItems_neverCalledInsideTransaction() = runTest {
        val ref = AlbumRef.Bucket(7, "Playa")
        media.albumItems[ref] = keys(3, "p")
        var inTx = false
        media.onItems = { if (db.inTransaction()) inTx = true }
        val id = repo.save(Carousel(name = "Playa", rhythm = inOrder, album = ref))
        repo.assign(id, Target.BOTH)
        repo.advance(id)
        repo.applyMedia(MediaKey("x"), setOf(LOCK, HOME), keep = true)
        repo.dropMissing(id, MediaKey("p3"))
        repo.current(LOCK)
        assertFalse(inTx)
    }

    @Test fun dropMissing_concurrentAppend_isNotLost() = runTest {
        val id = carousel("A", keys(3))
        repo.assignScreen(LOCK, id)
        repo.onGapForTest = {
            repo.onGapForTest = null
            val fresh = repo.get(id)!!
            repo.save(fresh.copy(items = fresh.items + MediaKey("m4")))
        }
        repo.dropMissing(id, MediaKey("m2"))
        assertEquals(listOf("m1", "m3", "m4"), repo.get(id)!!.items.map { it.value })
    }

    @Test fun applyMedia_assignmentChangedToUnresolvedAlbum_keepsItsRotation() = runTest {
        val ref = AlbumRef.Bucket(7, "Playa")
        media.albumItems[ref] = keys(3, "p")
        val a = carousel("A", keys(2, "a"))
        val album = repo.save(Carousel(name = "Playa", rhythm = inOrder, album = ref))
        repo.assignScreen(LOCK, a)
        repo.assignScreen(HOME, album)
        repo.advance(album) // p2
        val before = repo.observeRotations().first()[album]
        repo.onGapForTest = {
            repo.onGapForTest = null
            repo.assignScreen(LOCK, album) // la asignación cambia tras la lectura previa
        }
        repo.applyMedia(MediaKey("x"), setOf(LOCK), keep = true)
        assertEquals(before, repo.observeRotations().first()[album])
        assertEquals(CarouselRef(album), repo.observeAssignments().first()[LOCK])
    }

    @Test fun advance_albumChangedDuringGap_doesNotAdvance() = runTest {
        val ref = AlbumRef.Bucket(7, "Playa")
        media.albumItems[ref] = keys(3, "p")
        val id = repo.save(Carousel(name = "Playa", rhythm = inOrder, album = ref))
        repo.assignScreen(LOCK, id)
        var afterSave: RotationState? = null
        repo.onGapForTest = {
            repo.onGapForTest = null
            repo.save(repo.get(id)!!.copy(album = AlbumRef.Favorites))
            afterSave = repo.observeRotations().first()[id]
        }
        assertEquals(null, repo.advance(id))
        assertEquals(afterSave, repo.observeRotations().first()[id])
    }
}
