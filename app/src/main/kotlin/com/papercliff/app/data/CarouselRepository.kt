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
     * transacción de Room: las rutas con transacción lo resuelven antes y pasan el resultado.
     */
    suspend fun resolvedItems(c: Carousel): List<MediaKey> =
        c.album?.let { media.items(it) } ?: c.items

    // ---------- asignación ----------
    // En todas las operaciones con transacción, la consulta a la galería se hace antes de abrirla
    // (si lanza, la excepción se propaga y el estado queda intacto) y el bloque transaccional
    // solo toca la base de datos.

    suspend fun assign(carouselId: Long, target: Target) {
        val c = get(carouselId) ?: return
        val pre = preResolve(c, assignedCarouselIds())
        db.withTransaction {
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
        val c = get(carouselId) ?: return
        val pre = preResolve(c)
        db.withTransaction {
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
        return currentOf(a, preResolve(null, setOf(ref.carouselId)))
    }

    // ---------- rotación ----------

    /**
     * Avanza la rotación. La lista del álbum se consulta antes de la transacción: si la galería
     * lanza (p. ej. `SecurityException`), la excepción se propaga y el estado queda sin cambios.
     */
    suspend fun advance(carouselId: Long): MediaKey? {
        val c = get(carouselId) ?: return null
        val items = resolvedItems(c)
        if (items.isEmpty()) return null
        return db.withTransaction {
            val state = rotDao.get(carouselId)?.toState()
                ?: Rotation.start(carouselId, items, c.rhythm.order, clock.now())
            val reconciled = Rotation.reconcile(state, items, c.rhythm.order)
            val next = Rotation.next(reconciled, items, c.rhythm.order, clock.now())
            rotDao.put(next.toEntity())
            Rotation.current(next)
        }
    }

    suspend fun resetClock(carouselIds: Set<Long>) {
        if (carouselIds.isEmpty()) return
        rotDao.resetClock(carouselIds, clock.now())
    }

    suspend fun applyMedia(media: MediaKey, screens: Set<Screen>, keep: Boolean) {
        val ids = assignDao.all().filter { it.screen in screens }.mapNotNull { it.carouselId }.toSet()
        val pre = preResolve(null, ids)
        db.withTransaction {
            for (screen in screens) {
                val a = assignmentOf(screen)
                val c = (a as? ScreenAssignment.CarouselRef)?.let { get(it.carouselId) }
                if (c == null) {
                    put(screen, ScreenAssignment.Fixed(media))
                    continue
                }
                val state = ensureState(c, pre)
                val items = itemsOf(c, pre)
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
        val c = get(carouselId) ?: return
        val items = resolvedItems(c).filter { it != media }
        db.withTransaction {
            if (c.album == null) {
                val kept = c.items.filter { it != media }
                carouselDao.clearItems(carouselId)
                carouselDao.insertItems(kept.mapIndexed { i, m -> CarouselItemEntity(carouselId = carouselId, position = i, mediaKey = m.value) })
            }
            val row = rotDao.get(carouselId) ?: return@withTransaction
            var state = row.toState()
            if (state.temp == media) state = state.copy(temp = null)
            rotDao.put(Rotation.reconcile(state, items, c.rhythm.order).toEntity())
        }
    }

    // ---------- internos ----------

    /** Elementos ya resueltos por carrusel; se calculan fuera de la transacción. */
    private fun itemsOf(c: Carousel, pre: Resolved): List<MediaKey> =
        pre[c.id] ?: if (c.album == null) c.items else emptyList()

    /** Resuelve (fuera de la transacción) los elementos de [first] y de los carruseles [ids]. */
    private suspend fun preResolve(first: Carousel?, ids: Set<Long> = emptySet()): Resolved {
        val out = HashMap<Long, List<MediaKey>>()
        first?.let { out[it.id] = resolvedItems(it) }
        for (id in ids) {
            if (id in out) continue
            get(id)?.let { out[id] = resolvedItems(it) }
        }
        return out
    }

    private suspend fun assignedCarouselIds(): Set<Long> =
        assignDao.all().mapNotNull { it.carouselId }.toSet()

    private suspend fun ensureState(c: Carousel, pre: Resolved): RotationState {
        rotDao.get(c.id)?.let { return it.toState() }
        val s = Rotation.start(c.id, itemsOf(c, pre), c.rhythm.order, clock.now())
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
                    ?: Rotation.start(c.id, itemsOf(c, pre), c.rhythm.order, clock.now())
                Rotation.current(state)
            }
        }
    }
}

private typealias Resolved = Map<Long, List<MediaKey>>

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
