package com.papercliff.app.data

import androidx.room.withTransaction
import com.papercliff.app.core.Clock
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.RotationState
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Triggers
import com.papercliff.app.media.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CarouselRepository(
    private val db: PaperCliffDb,
    private val media: MediaRepository,
    private val clock: Clock,
) {
    private val carouselDao get() = db.carousels()
    private val assignDao get() = db.assignments()
    private val rotDao get() = db.rotations()

    // ---------- observación ----------

    fun observeCarousels(): Flow<List<Carousel>> =
        combine(carouselDao.observeAll(), carouselDao.observeItems()) { cs, items ->
            val byCarousel = items.groupBy { it.carouselId }
            cs.map { e -> e.toCarousel(byCarousel[e.id].orEmpty().map { MediaKey(it.mediaKey) }) }
        }

    fun observeAssignments(): Flow<Map<Screen, ScreenAssignment>> =
        assignDao.observeAll().map { rows ->
            val byScreen = rows.associateBy { it.screen }
            Screen.entries.associateWith { byScreen[it].toAssignment() }
        }

    fun observeRotations(): Flow<Map<Long, RotationState>> =
        rotDao.observeAll().map { rows -> rows.associate { it.carouselId to it.toState() } }

    // ---------- carruseles ----------

    suspend fun get(id: Long): Carousel? {
        val e = carouselDao.get(id) ?: return null
        return e.toCarousel(carouselDao.items(id).map { MediaKey(it.mediaKey) })
    }

    /**
     * Prueba: se ejecuta entre la lectura previa (fuera de la transacción) y la transacción,
     * para provocar de forma determinista una escritura concurrente.
     */
    @androidx.annotation.VisibleForTesting
    internal var onGapForTest: (suspend () -> Unit)? = null

    private suspend fun gap() { onGapForTest?.invoke() }

    /**
     * Guarda el carrusel y adapta su rotación a la lista nueva. Los elementos de un álbum se
     * consultan a [MediaRepository] ANTES de abrir la transacción; si esa consulta lanza una
     * excepción, se propaga y no se escribe nada.
     */
    suspend fun save(c: Carousel): Long {
        val resolved = resolvedItems(c)
        return db.withTransaction {
            val createdAt = if (c.id != 0L) carouselDao.createdAt(c.id) else null
            val id = carouselDao.upsert(c.toEntity(createdAt ?: clock.now()))
                .let { if (c.id != 0L) c.id else it }
            carouselDao.clearItems(id)
            carouselDao.insertItems(c.items.mapIndexed { i, m -> CarouselItemEntity(carouselId = id, position = i, mediaKey = m.value) })
            // Si ya rotaba, la bolsa se adapta a la lista nueva sin perder el elemento actual.
            rotDao.get(id)?.let { row ->
                val reconciled = Rotation.reconcile(row.toState(), resolved, c.rhythm.order)
                rotDao.put(reconciled.toEntity())
            }
            id
        }
    }

    suspend fun delete(id: Long) = db.withTransaction {
        assignDao.clearCarousel(id)
        rotDao.delete(id)
        carouselDao.delete(id)
    }

    /**
     * Elementos del carrusel: los del álbum (vía [MediaRepository], que puede tardar y lanzar
     * excepciones, p. ej. permiso revocado) o su lista propia. Nunca se llama dentro de una
     * transacción de Room.
     */
    suspend fun resolvedItems(c: Carousel): List<MediaKey> =
        c.album?.let { media.items(it) } ?: c.items

    /** Las fotos que usa algo: la lista de un carrusel, la foto fija de una pantalla o una rotación (bolsa y temporal). */
    suspend fun mediaInUse(): Set<MediaKey> =
        observeCarousels().first().flatMap { it.items }.toSet() +
            observeAssignments().first().values.mapNotNull { (it as? ScreenAssignment.Fixed)?.media } +
            observeRotations().first().values.flatMap { it.bag + listOfNotNull(it.temp) }

    // ---------- asignación ----------
    // Regla común de todas las operaciones con transacción:
    //  1. Fuera: se consulta a la galería la lista de los álbumes implicados (`Resolved`, por álbum).
    //     Si lanza (p. ej. SecurityException) la excepción se propaga y no se escribe nada.
    //  2. Dentro: solo se toca la BD. Los carruseles se releen frescos (items, ritmo y álbum) y de
    //     fuera solo se usa la lista del álbum. Si un carrusel fresco tiene un álbum para el que no
    //     hay lista resuelta, no se reconcilia ni se reescribe su rotación (queda intacta).

    suspend fun assign(carouselId: Long, target: Target) {
        val pre = preResolve(albumsOf(setOf(carouselId) + assignedCarouselIds()))
        gap()
        db.withTransaction {
            val c = get(carouselId) ?: return@withTransaction
            ensureState(c, pre)
            val ref = ScreenAssignment.CarouselRef(carouselId)
            val lock = assignmentOf(Screen.LOCK)
            val home = assignmentOf(Screen.HOME)
            when (target) {
                Target.BOTH -> {
                    put(Screen.LOCK, ref); put(Screen.HOME, ref)
                }
                Target.LOCK_ONLY -> {
                    val newHome = resolveFrozen(home, pre)
                    put(Screen.LOCK, ref); put(Screen.HOME, newHome)
                }
                Target.HOME_ONLY -> {
                    val newLock = resolveFrozen(lock, pre)
                    put(Screen.LOCK, newLock); put(Screen.HOME, ref)
                }
                Target.DISTINCT -> {
                    val newHome = freezeIfSame(home, carouselId, pre)
                    put(Screen.LOCK, ref); put(Screen.HOME, newHome)
                }
            }
        }
    }

    suspend fun assignScreen(screen: Screen, carouselId: Long) {
        val pre = preResolve(albumsOf(setOf(carouselId)))
        gap()
        db.withTransaction {
            val c = get(carouselId) ?: return@withTransaction
            ensureState(c, pre)
            put(screen, ScreenAssignment.CarouselRef(carouselId))
        }
    }

    suspend fun assignFixed(screen: Screen, media: MediaKey) = db.withTransaction {
        put(screen, ScreenAssignment.Fixed(media))
    }

    /** La pantalla deja de seguir su carrusel y se queda con la foto que mostraba (o `None`). */
    private suspend fun resolveFrozen(a: ScreenAssignment, pre: Resolved): ScreenAssignment = when (a) {
        is ScreenAssignment.CarouselRef -> currentOf(a, pre)?.let { ScreenAssignment.Fixed(it) } ?: ScreenAssignment.None
        else -> a
    }

    /** Solo congela la pantalla si seguía a [carouselId]; con otro carrusel no cambia. */
    private suspend fun freezeIfSame(a: ScreenAssignment, carouselId: Long, pre: Resolved): ScreenAssignment =
        if (a is ScreenAssignment.CarouselRef && a.carouselId == carouselId) resolveFrozen(a, pre) else a

    suspend fun current(screen: Screen): MediaKey? {
        val a = assignmentOf(screen)
        val ref = a as? ScreenAssignment.CarouselRef ?: return currentOf(a, emptyMap())
        return currentOf(a, preResolve(albumsOf(setOf(ref.carouselId))))
    }

    // ---------- rotación ----------

    /**
     * Avanza la rotación. La lista del álbum se consulta antes de la transacción: si la galería
     * lanza (p. ej. `SecurityException`), la excepción se propaga y el estado queda sin cambios.
     * Dentro se relee el carrusel; si su álbum cambió desde la consulta, no avanza y devuelve null.
     */
    suspend fun advance(carouselId: Long): MediaKey? {
        val pre = preResolve(albumsOf(setOf(carouselId)))
        gap()
        return db.withTransaction {
            val c = get(carouselId) ?: return@withTransaction null
            val items = itemsOf(c, pre) ?: return@withTransaction null
            if (items.isEmpty()) return@withTransaction null
            val state = rotDao.get(carouselId)?.toState()
                ?: Rotation.start(carouselId, items, c.rhythm.order, clock.now())
            val reconciled = Rotation.reconcile(state, items, c.rhythm.order)
            val next = Rotation.next(reconciled, items, c.rhythm.order, clock.now())
            rotDao.put(next.toEntity())
            Rotation.current(next)
        }
    }

    /** [at] permite fijar un instante distinto de ahora (al reanudar tras una pausa, para seguir la cuenta atrás). */
    suspend fun resetClock(carouselIds: Set<Long>, at: Long = clock.now()) {
        if (carouselIds.isEmpty()) return
        rotDao.resetClock(carouselIds, at)
    }

    suspend fun applyMedia(media: MediaKey, screens: Set<Screen>, keep: Boolean) {
        val ids = assignDao.all().filter { it.screen in screens }.mapNotNull { it.carouselId }.toSet()
        val pre = preResolve(albumsOf(ids))
        gap()
        db.withTransaction {
            for (screen in screens) {
                val a = assignmentOf(screen)
                val c = (a as? ScreenAssignment.CarouselRef)?.let { get(it.carouselId) }
                if (c == null) {
                    put(screen, ScreenAssignment.Fixed(media))
                    continue
                }
                // Álbum sin lista resuelta (la asignación cambió tras la consulta): no se toca su rotación.
                val items = itemsOf(c, pre) ?: continue
                val state = ensureState(c, pre) ?: continue
                val updated = Rotation.applyMedia(Rotation.reconcile(state, items, c.rhythm.order), media, keep, clock.now())
                rotDao.put(updated.toEntity())
                // Con «conservar» la foto también entra en la lista del carrusel (los de álbum se alimentan del álbum).
                if (keep && c.album == null && media !in c.items) {
                    val before = Rotation.current(state)
                    val at = before?.let { c.items.indexOf(it) }?.takeIf { it >= 0 }?.plus(1) ?: c.items.size
                    val newItems = c.items.toMutableList().apply { add(at, media) }
                    carouselDao.clearItems(c.id)
                    carouselDao.insertItems(newItems.mapIndexed { i, m -> CarouselItemEntity(carouselId = c.id, position = i, mediaKey = m.value) })
                }
            }
        }
    }

    suspend fun dropMissing(carouselId: Long, media: MediaKey) {
        val pre = preResolve(albumsOf(setOf(carouselId)))
        gap()
        db.withTransaction {
            val c = get(carouselId) ?: return@withTransaction
            val items = (itemsOf(c, pre) ?: return@withTransaction).filter { it != media }
            if (c.album == null) {
                carouselDao.clearItems(carouselId)
                carouselDao.insertItems(items.mapIndexed { i, m -> CarouselItemEntity(carouselId = carouselId, position = i, mediaKey = m.value) })
            }
            val row = rotDao.get(carouselId) ?: return@withTransaction
            var state = row.toState()
            if (state.temp == media) state = state.copy(temp = null)
            rotDao.put(Rotation.reconcile(state, items, c.rhythm.order).toEntity())
        }
    }

    // ---------- internos ----------

    /**
     * Elementos de [c] con datos frescos: su lista propia, o la del álbum si ya estaba resuelta
     * para ESE álbum. Sin lista resuelta devuelve null (el llamador no debe tocar su rotación).
     */
    private fun itemsOf(c: Carousel, pre: Resolved): List<MediaKey>? =
        c.album?.let { pre[it] } ?: if (c.album == null) c.items else null

    /** Álbumes de los carruseles [ids] (lectura de BD, sin galería). */
    private suspend fun albumsOf(ids: Set<Long>): Set<AlbumRef> =
        ids.mapNotNull { get(it)?.album }.toSet()

    /** Consulta a la galería, fuera de cualquier transacción, la lista de cada álbum. */
    private suspend fun preResolve(albums: Set<AlbumRef>): Resolved =
        albums.associateWith { media.items(it) }

    private suspend fun assignedCarouselIds(): Set<Long> =
        assignDao.all().mapNotNull { it.carouselId }.toSet()

    /** Estado de rotación de [c]; lo crea si falta. Null si faltara y no hay lista resuelta. */
    private suspend fun ensureState(c: Carousel, pre: Resolved): RotationState? {
        rotDao.get(c.id)?.let { return it.toState() }
        val items = itemsOf(c, pre) ?: return null
        val s = Rotation.start(c.id, items, c.rhythm.order, clock.now())
        rotDao.put(s.toEntity())
        return s
    }

    private suspend fun assignmentOf(screen: Screen): ScreenAssignment =
        assignDao.all().firstOrNull { it.screen == screen }.toAssignment()

    private suspend fun put(screen: Screen, a: ScreenAssignment) {
        assignDao.put(
            when (a) {
                is ScreenAssignment.CarouselRef -> ScreenAssignmentEntity(screen, a.carouselId, null)
                is ScreenAssignment.Fixed -> ScreenAssignmentEntity(screen, null, a.media.value)
                ScreenAssignment.None -> ScreenAssignmentEntity(screen, null, null)
            },
        )
    }

    private suspend fun currentOf(a: ScreenAssignment, pre: Resolved): MediaKey? = when (a) {
        is ScreenAssignment.Fixed -> a.media
        ScreenAssignment.None -> null
        is ScreenAssignment.CarouselRef -> {
            val c = get(a.carouselId)
            if (c == null) null else {
                val state = rotDao.get(c.id)?.toState()
                    ?: itemsOf(c, pre)?.let { Rotation.start(c.id, it, c.rhythm.order, clock.now()) }
                state?.let { Rotation.current(it) }
            }
        }
    }
}

private typealias Resolved = Map<AlbumRef, List<MediaKey>>

// ---------- mapeos ----------

private fun ScreenAssignmentEntity?.toAssignment(): ScreenAssignment = when {
    this == null -> ScreenAssignment.None
    carouselId != null -> ScreenAssignment.CarouselRef(carouselId)
    fixedMediaKey != null -> ScreenAssignment.Fixed(MediaKey(fixedMediaKey))
    else -> ScreenAssignment.None
}

private fun RotationStateEntity.toState() = RotationState(
    carouselId = carouselId,
    cycle = cycle,
    index = idx,
    lastChangeAt = lastChangeAt,
    temp = tempMediaKey?.let(::MediaKey),
    bag = bag.splitBag(),
)

private fun RotationState.toEntity() = RotationStateEntity(
    carouselId = carouselId,
    cycle = cycle,
    idx = index,
    lastChangeAt = lastChangeAt,
    tempMediaKey = temp?.value,
    bag = bag.joinBag(),
)

private fun CarouselEntity.toCarousel(items: List<MediaKey>) = Carousel(
    id = id,
    name = name,
    target = target,
    rhythm = Rhythm(
        intervalMin = intervalMin,
        order = orderMode,
        transition = transition,
        triggers = Triggers(trigUnlock, trigDoubleTap, trigCharge, waitScreenOff),
    ),
    blurOnHome = blurOnHome,
    album = when (albumKind) {
        "BUCKET" -> AlbumRef.Bucket(albumBucketId ?: 0, albumName.orEmpty())
        "FAVORITES" -> AlbumRef.Favorites
        else -> null
    },
    items = items,
)

private fun Carousel.toEntity(createdAt: Long) = CarouselEntity(
    id = id,
    name = name,
    target = target,
    intervalMin = rhythm.intervalMin,
    orderMode = rhythm.order,
    transition = rhythm.transition,
    trigUnlock = rhythm.triggers.unlock,
    trigDoubleTap = rhythm.triggers.doubleTap,
    trigCharge = rhythm.triggers.charge,
    waitScreenOff = rhythm.triggers.waitScreenOff,
    blurOnHome = blurOnHome,
    albumKind = when (album) {
        is AlbumRef.Bucket -> "BUCKET"
        AlbumRef.Favorites -> "FAVORITES"
        null -> null
    },
    albumBucketId = (album as? AlbumRef.Bucket)?.id,
    albumName = (album as? AlbumRef.Bucket)?.name,
    createdAt = createdAt,
)
