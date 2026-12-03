package com.papercliff.app.domain

import kotlin.random.Random

/** Lógica pura de rotación de un carrusel (sin Android). Todo es determinista. */
object Rotation {

    fun start(carouselId: Long, items: List<MediaKey>, order: Order, now: Long): RotationState =
        RotationState(
            carouselId = carouselId,
            cycle = 0,
            index = 0,
            lastChangeAt = now,
            temp = null,
            bag = bagFor(carouselId, 0, items, order, null),
        )

    fun current(s: RotationState): MediaKey? = s.temp ?: s.bag.getOrNull(s.index)

    /** Avanza al siguiente elemento: borra el temporal y sigue con `bag[index+1]`. */
    fun next(s: RotationState, items: List<MediaKey>, order: Order, now: Long): RotationState {
        val idx = s.index + 1
        if (idx < s.bag.size) return s.copy(index = idx, temp = null, lastChangeAt = now)
        val cycle = s.cycle + 1
        return s.copy(
            cycle = cycle,
            index = 0,
            temp = null,
            lastChangeAt = now,
            bag = bagFor(s.carouselId, cycle, items, order, s.bag.lastOrNull()),
        )
    }

    /** Adapta la bolsa a la lista actual: conserva el elemento actual, quita los que ya no están y añade los nuevos. */
    fun reconcile(s: RotationState, items: List<MediaKey>, order: Order): RotationState {
        val present = items.toSet()
        val survivors = s.bag.filter { it in present }
        val kept = survivors.toSet() // una vez: dentro del filter sería cuadrático con un álbum entero
        val bag = when (order) {
            Order.IN_ORDER -> items
            Order.RANDOM -> survivors + items.filter { it !in kept }
        }
        val cur = s.bag.getOrNull(s.index)
        val index = when {
            bag.isEmpty() -> 0
            cur != null && cur in present -> bag.indexOf(cur)
            else -> s.bag.take(s.index).count { it in present }.coerceAtMost(bag.size - 1)
        }
        return s.copy(bag = bag, index = index)
    }

    /** Muestra [media]. Si ya está en la bolsa salta a ella; con [keep] la inserta tras la actual; si no, queda como temporal. */
    fun applyMedia(s: RotationState, media: MediaKey, keep: Boolean, now: Long): RotationState {
        val at = s.bag.indexOf(media)
        return when {
            at >= 0 -> s.copy(index = at, temp = null, lastChangeAt = now)
            keep -> {
                val pos = if (s.bag.isEmpty()) 0 else s.index + 1
                s.copy(bag = s.bag.toMutableList().apply { add(pos, media) }, index = pos, temp = null, lastChangeAt = now)
            }
            else -> s.copy(temp = media, lastChangeAt = now)
        }
    }

    /** Los próximos [count] elementos tras el actual, entrando en las vueltas siguientes igual que lo hará `next`. */
    fun upcoming(s: RotationState, items: List<MediaKey>, order: Order, count: Int): List<MediaKey> {
        if (count <= 0) return emptyList()
        val out = ArrayList<MediaKey>(count)
        var bag = s.bag
        var cycle = s.cycle
        var from = s.index + 1
        while (out.size < count) {
            while (from < bag.size && out.size < count) out += bag[from++]
            if (out.size >= count) break
            val nextBag = bagFor(s.carouselId, cycle + 1, items, order, bag.lastOrNull())
            if (nextBag.isEmpty()) break
            cycle++
            bag = nextBag
            from = 0
        }
        return out
    }

    fun bagFor(carouselId: Long, cycle: Int, items: List<MediaKey>, order: Order, avoidFirst: MediaKey?): List<MediaKey> {
        if (order == Order.IN_ORDER) return items
        val shuffled = items.shuffled(Random(carouselId * 1_000_003 + cycle)).toMutableList()
        if (shuffled.size > 1 && shuffled[0] == avoidFirst) {
            val t = shuffled[0]; shuffled[0] = shuffled[1]; shuffled[1] = t
        }
        return shuffled
    }
}
