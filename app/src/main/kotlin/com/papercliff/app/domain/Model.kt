package com.papercliff.app.domain

enum class Screen { LOCK, HOME }

enum class Target(val label: String, val desc: String) {
    BOTH("Bloqueo e inicio", "El mismo fondo en las dos"),
    LOCK_ONLY("Solo bloqueo", "El inicio no cambia"),
    HOME_ONLY("Solo inicio", "El bloqueo no cambia"),
    DISTINCT("Uno distinto en cada una", "El inicio sigue con «%s»"),
}

enum class Order(val label: String) { IN_ORDER("En orden"), RANDOM("Aleatorio") }

enum class Transition(val label: String) { FADE("Fundido"), CUT("Corte"), SOFT_ZOOM("Zoom suave") }

data class Triggers(
    val unlock: Boolean = true,
    val doubleTap: Boolean = true,
    val charge: Boolean = false,
    val waitScreenOff: Boolean = true,
)

enum class TriggerKind { UNLOCK, DOUBLE_TAP, CHARGE, WAIT_SCREEN_OFF }

data class Rhythm(
    val intervalMin: Int = 10,
    val order: Order = Order.RANDOM,
    val transition: Transition = Transition.FADE,
    val triggers: Triggers = Triggers(),
)

/** `content://…`, `file://…` o, solo en pruebas, `demo:<id>`. */
@JvmInline
value class MediaKey(val value: String)

sealed interface AlbumRef {
    data class Bucket(val id: Long, val name: String) : AlbumRef
    data object Favorites : AlbumRef
}

data class Carousel(
    val id: Long = 0,
    val name: String,
    val target: Target = Target.DISTINCT,
    val rhythm: Rhythm = Rhythm(),
    val blurOnHome: Boolean = false,
    val album: AlbumRef? = null,
    val items: List<MediaKey> = emptyList(),
)

enum class FilterName(val label: String) {
    ORIGINAL("Original"), PAPEL("Papel"), MONO("Mono"), FRIO("Frío"), CALIDO("Cálido"), NOCHE("Noche"),
}

data class Edit(
    val filter: FilterName = FilterName.ORIGINAL,
    val blurPx: Int = 0,
    val dimPct: Int = 0,
    val zoomPct: Int = 100,
    val panX: Float = 50f,
    val panY: Float = 50f,
)

data class RotationState(
    val carouselId: Long,
    val cycle: Int,
    val index: Int,
    val lastChangeAt: Long,
    val temp: MediaKey?,
    val bag: List<MediaKey>,
)

sealed interface ScreenAssignment {
    data class CarouselRef(val carouselId: Long) : ScreenAssignment
    data class Fixed(val media: MediaKey) : ScreenAssignment
    data object None : ScreenAssignment
}
