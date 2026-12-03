package com.papercliff.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RotationTest {
    private val k = (1..5).map { MediaKey("m$it") }
    @Test fun inOrder_cycles() { var s = Rotation.start(1, k, Order.IN_ORDER, 0); repeat(5) { s = Rotation.next(s, k, Order.IN_ORDER, 1) }; assertEquals(k[0], Rotation.current(s)); assertEquals(1, s.cycle) }
    @Test fun random_visitsAllBeforeRepeating_andNoImmediateRepeat() {
        var s = Rotation.start(7, k, Order.RANDOM, 0); val seen = mutableListOf(Rotation.current(s)!!)
        repeat(4) { s = Rotation.next(s, k, Order.RANDOM, 1); seen += Rotation.current(s)!! }
        assertEquals(k.toSet(), seen.toSet()); val last = seen.last(); s = Rotation.next(s, k, Order.RANDOM, 2); assertNotEquals(last, Rotation.current(s))
    }
    @Test fun temp_showsThenContinuesAfterOriginal() {   // doApply sin «Añadir» del prototipo
        var s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 1); s = Rotation.applyMedia(s, MediaKey("x"), keep = false, now = 5)
        assertEquals(MediaKey("x"), Rotation.current(s)); s = Rotation.next(s, k, Order.IN_ORDER, 6); assertEquals(k[2], Rotation.current(s)); assertNull(s.temp)
    }
    @Test fun keep_insertsAfterCurrent() { var s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 1); s = Rotation.applyMedia(s, MediaKey("x"), keep = true, now = 5); assertEquals(listOf(k[0], k[1], MediaKey("x"), k[2], k[3], k[4]), s.bag); assertEquals(2, s.index) }
    @Test fun applyExisting_jumpsToIt() { var s = Rotation.start(1, k, Order.IN_ORDER, 0); s = Rotation.applyMedia(s, k[3], keep = true, now = 5); assertEquals(k[3], Rotation.current(s)); assertEquals(5, s.bag.size) }
    @Test fun reconcile_keepsCurrent_dropsMissing_appendsNew() { val s0 = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 2); val items = listOf(k[0], k[2], k[4], MediaKey("n")); val s = Rotation.reconcile(s0, items, Order.IN_ORDER); assertEquals(k[2], Rotation.current(s)); assertEquals(items, s.bag) }

    // Aleatorio con «Usar todo el álbum»: n son todas las fotos y se reconcilia en cada cambio (cuadrático, ≈ 8 s con 20 000).
    @Test(timeout = 2_000) fun reconcile_random_bigAlbum_keepsBagOrderThenNew() {
        val old = (0 until 20_000).map { MediaKey("a$it") }
        val s0 = Rotation.start(1, old, Order.RANDOM, 0)
        val s = Rotation.reconcile(s0, old.drop(1) + MediaKey("n1") + MediaKey("n2"), Order.RANDOM)
        assertEquals(s0.bag - old[0] + MediaKey("n1") + MediaKey("n2"), s.bag)
    }
    @Test fun upcoming_crossesIntoNextCycle() { val s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 4); assertEquals(listOf(k[0], k[1]), Rotation.upcoming(s, k, Order.IN_ORDER, 2)) }
    @Test fun next_singleItem_staysSame() { val one = listOf(k[0]); assertEquals(k[0], Rotation.current(Rotation.next(Rotation.start(1, one, Order.RANDOM, 0), one, Order.RANDOM, 1))) }
    @Test fun current_empty_isNull() { assertNull(Rotation.current(Rotation.start(1, emptyList(), Order.RANDOM, 0))) }
    @Test fun next_setsLastChangeAt() { assertEquals(99, Rotation.next(Rotation.start(1, k, Order.RANDOM, 0), k, Order.RANDOM, 99).lastChangeAt) }
}
