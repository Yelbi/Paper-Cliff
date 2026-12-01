### Task 4: Modelo de dominio y formatos

**Files:**
- Create: `app/src/main/kotlin/com/papercliff/app/domain/Model.kt`
- Create: `app/src/main/kotlin/com/papercliff/app/core/{Formats.kt, Clock.kt}`
- Test: `app/src/test/kotlin/com/papercliff/app/core/FormatsTest.kt`

**Interfaces:**
- Produces (`domain`):
  - `enum class Screen { LOCK, HOME }`
  - `enum class Target(val label: String, val desc: String) { BOTH("Bloqueo e inicio","El mismo fondo en las dos"), LOCK_ONLY("Solo bloqueo","El inicio no cambia"), HOME_ONLY("Solo inicio","El bloqueo no cambia"), DISTINCT("Uno distinto en cada una","El inicio sigue con «%s»") }`
  - `enum class Order(val label: String) { IN_ORDER("En orden"), RANDOM("Aleatorio") }`
  - `enum class Transition(val label: String) { FADE("Fundido"), CUT("Corte"), SOFT_ZOOM("Zoom suave") }`
  - `data class Triggers(val unlock: Boolean = true, val doubleTap: Boolean = true, val charge: Boolean = false, val waitScreenOff: Boolean = true)`
  - `enum class TriggerKind { UNLOCK, DOUBLE_TAP, CHARGE, WAIT_SCREEN_OFF }`
  - `data class Rhythm(val intervalMin: Int = 10, val order: Order = Order.RANDOM, val transition: Transition = Transition.FADE, val triggers: Triggers = Triggers())`
  - `@JvmInline value class MediaKey(val value: String)`: `content://…`, `file://…` o, solo en pruebas, `demo:<id>`.
  - `sealed interface AlbumRef { data class Bucket(val id: Long, val name: String) : AlbumRef; data object Favorites : AlbumRef }`
  - `data class Carousel(val id: Long = 0, val name: String, val target: Target = Target.DISTINCT, val rhythm: Rhythm = Rhythm(), val blurOnHome: Boolean = false, val album: AlbumRef? = null, val items: List<MediaKey> = emptyList())`
  - `enum class FilterName(val label: String) { ORIGINAL("Original"), PAPEL("Papel"), MONO("Mono"), FRIO("Frío"), CALIDO("Cálido"), NOCHE("Noche") }`
  - `data class Edit(val filter: FilterName = FilterName.ORIGINAL, val blurPx: Int = 0, val dimPct: Int = 0, val zoomPct: Int = 100, val panX: Float = 50f, val panY: Float = 50f)`
  - `data class RotationState(val carouselId: Long, val cycle: Int, val index: Int, val lastChangeAt: Long, val temp: MediaKey?, val bag: List<MediaKey>)`
  - `sealed interface ScreenAssignment { data class CarouselRef(val carouselId: Long) : ScreenAssignment; data class Fixed(val media: MediaKey) : ScreenAssignment; data object None : ScreenAssignment }`
- Produces (`core`):
  - `fun interface Clock { fun now(): Long }`, `object SystemClockSource : Clock`.
  - `fun intervalLabel(min: Int): String`, `fun intervalBig(min: Int): Pair<String, String>`, `fun countdownLabel(seconds: Double): String`
  - `fun decimalEs(x: Double, digits: Int = 1): String`, `fun percentEs(x: Double): String`, `fun thousandsEs(n: Int): String`, `fun fondos(n: Int): String`
  - `fun rhythmLine(min: Int, order: Order): String`, `fun carouselMeta(count: Int, min: Int, order: Order): String`, `fun positionLabel(index: Int, total: Int): String`
  - `fun lockDateShort(d: LocalDate): String`, `fun lockDateLong(d: LocalDate): String`, `fun clockLabel(t: LocalTime): String`
  - Los nombres de días y meses en español van en arrays propios. No se usan formateadores de `Locale`, porque la JVM y el ICU de Android dan resultados distintos.

- [ ] **Paso 1: escribir las pruebas que fallan.**

```kotlin
class FormatsTest {
    @Test fun interval() { assertEquals(listOf("1 min","5 min","10 min","15 min","30 min","1 h","6 h","1 día"), listOf(1,5,10,15,30,60,360,1440).map(::intervalLabel)) }
    @Test fun intervalBig() { assertEquals("1" to "minuto", intervalBig(1)); assertEquals("10" to "minutos", intervalBig(10)); assertEquals("1" to "hora", intervalBig(60)); assertEquals("6" to "horas", intervalBig(360)); assertEquals("1" to "día", intervalBig(1440)) }
    @Test fun countdown() { assertEquals("07:42", countdownLabel(462.0)); assertEquals("07:42", countdownLabel(461.2)); assertEquals("00:00", countdownLabel(-3.0)); assertEquals("1:00:00", countdownLabel(3600.0)) }
    @Test fun numbers() { assertEquals("0,6", decimalEs(0.6)); assertEquals("2", decimalEs(2.0, 0)); assertEquals("0,6 %", percentEs(0.6)); assertEquals("1.204", thousandsEs(1204)); assertEquals("18", thousandsEs(18)) }
    @Test fun counts() { assertEquals("1 fondo", fondos(1)); assertEquals("12 fondos", fondos(12)) }
    @Test fun lines() {
        assertEquals("Cada 10 min · aleatorio", rhythmLine(10, Order.RANDOM))
        assertEquals("12 fondos · cada 10 min · aleatorio", carouselMeta(12, 10, Order.RANDOM))
        assertEquals("6 fondos · cada 1 h · en orden", carouselMeta(6, 60, Order.IN_ORDER))
        assertEquals("04 / 12", positionLabel(3, 12))
    }
    @Test fun dates() {
        val d = LocalDate.of(2026, 11, 27)
        assertEquals("jueves, 27 nov", lockDateShort(d)); assertEquals("jueves, 27 de noviembre", lockDateLong(d)); assertEquals("9:41", clockLabel(LocalTime.of(9, 41)))
    }
}
```

- [ ] **Paso 2: ejecutarlas y ver que fallan.**
  - Run: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.core.FormatsTest"`
  - Expected: no compila.
- [ ] **Paso 3: implementar `Model.kt`, `Formats.kt` y `Clock.kt`** con las firmas de arriba. `countdownLabel` redondea hacia arriba y nunca baja de 0, como `mmss` del prototipo.
- [ ] **Paso 4: ejecutar y ver que pasan.**
  - Run: el comando del paso 2.
  - Expected: 7 pruebas superadas.
- [ ] **Paso 5: commit.** `git commit -m "Modelo de dominio y formatos del prototipo"` (con `git add` de los archivos nuevos)

