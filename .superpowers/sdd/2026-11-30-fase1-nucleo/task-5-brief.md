### Task 5: Rotación de los carruseles

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/domain/Rotation.kt`
- Test: `app/src/test/kotlin/com/papercliff/app/domain/RotationTest.kt`

**Interfaces:**
- Consumes: `RotationState`, `MediaKey` y `Order` (Tarea 4).
- Produces: `object Rotation` con:
  - `fun start(carouselId: Long, items: List<MediaKey>, order: Order, now: Long): RotationState`
  - `fun current(s: RotationState): MediaKey?`: devuelve `temp ?: bag.getOrNull(index)`.
  - `fun next(s: RotationState, items: List<MediaKey>, order: Order, now: Long): RotationState`
  - `fun reconcile(s: RotationState, items: List<MediaKey>, order: Order): RotationState`
  - `fun applyMedia(s: RotationState, media: MediaKey, keep: Boolean, now: Long): RotationState`
  - `fun upcoming(s: RotationState, items: List<MediaKey>, order: Order, count: Int): List<MediaKey>`
  - `fun bagFor(carouselId: Long, cycle: Int, items: List<MediaKey>, order: Order, avoidFirst: MediaKey?): List<MediaKey>`
- La mezcla es determinista: `items.shuffled(Random(carouselId * 1_000_003 + cycle))`. Si el primero es igual a `avoidFirst` y hay más de uno, se intercambian el primero y el segundo. Gracias a eso, `upcoming` puede calcular la vuelta siguiente.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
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
    @Test fun upcoming_crossesIntoNextCycle() { val s = Rotation.start(1, k, Order.IN_ORDER, 0).copy(index = 4); assertEquals(listOf(k[0], k[1]), Rotation.upcoming(s, k, Order.IN_ORDER, 2)) }
    @Test fun next_singleItem_staysSame() { val one = listOf(k[0]); assertEquals(k[0], Rotation.current(Rotation.next(Rotation.start(1, one, Order.RANDOM, 0), one, Order.RANDOM, 1))) }
    @Test fun current_empty_isNull() { assertNull(Rotation.current(Rotation.start(1, emptyList(), Order.RANDOM, 0))) }
    @Test fun next_setsLastChangeAt() { assertEquals(99, Rotation.next(Rotation.start(1, k, Order.RANDOM, 0), k, Order.RANDOM, 99).lastChangeAt) }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.domain.RotationTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar `Rotation`** con las firmas de arriba. `next` empieza vuelta nueva al pasar del final, con `avoidFirst = bag.last()`.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 10 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Rotación: orden, aleatorio sin repetir, temporales y reconciliación"`

