package com.papercliff.app.ui.home

import android.content.res.Resources
import com.papercliff.app.R
import com.papercliff.app.core.carouselMeta
import com.papercliff.app.core.clockLabel
import com.papercliff.app.core.countdownLabel
import com.papercliff.app.core.fondos
import com.papercliff.app.core.lockDateShort
import com.papercliff.app.core.percentEs
import com.papercliff.app.core.positionLabel
import com.papercliff.app.core.rhythmLine
import com.papercliff.app.data.Settings
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.RotationState
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.Triggers
import com.papercliff.app.engine.EngineProblem
import com.papercliff.app.engine.EngineStatus
import java.time.Instant
import java.time.ZoneId

enum class LiveState { RUNNING, PAUSED }

sealed interface Banner {
    data object NotActive : Banner
    data object NoPermission : Banner
    data class NoItems(val name: String) : Banner
    data object BatteryPaused : Banner
    data object PendingScreenOff : Banner
}

data class MyCarouselUi(val id: Long, val name: String, val count: String, val cover: MediaKey?, val badge: String?, val active: Boolean)

data class HomeUiState(
    val target: Screen,
    val live: LiveState,
    val hero: MediaKey?,
    val next: MediaKey?,
    val after: MediaKey?,
    val edits: Map<MediaKey, Edit>,
    val heroPos: String,
    val countdown: String,
    val countdownLabel: String,
    val nextIn: String,
    val afterIn: String,
    val progress: Float,
    val rhythmLine: String,
    val dblHint: String,
    val cardTitle: String,
    val carouselName: String,
    val carouselMeta: String,
    val chips: Triggers,
    val myCarousels: List<MyCarouselUi>,
    val batteryLine: String,
    val banner: Banner?,
    /** Fecha y hora del reloj de bloqueo de la tarjeta grande (prototipo: «jueves, 27 nov» y «9:41»). */
    val lockDate: String,
    val lockTime: String,
) {
    companion object {
        val Initial = HomeUiState(
            Screen.LOCK, LiveState.RUNNING, null, null, null, emptyMap(), "", "", "", "", "", 0f, "", "", "", "", "",
            Triggers(), emptyList(), "", null, "", "",
        )
    }
}

/** Todo lo que hace falta para construir la pantalla, ya leído de repositorios, motor y comprobación del fondo. */
internal data class HomeInputs(
    val carousels: List<Carousel>,
    val assignments: Map<Screen, ScreenAssignment>,
    val rotations: Map<Long, RotationState>,
    val settings: Settings,
    val engine: EngineStatus,
    val target: Screen,
    val wallpaperActive: Boolean,
) {
    val carousel: Carousel? = (assignments[target] as? ScreenAssignment.CarouselRef)
        ?.let { ref -> carousels.firstOrNull { it.id == ref.carouselId } }
    val rotation: RotationState? = carousel?.let { rotations[it.id] }

    /** Actual, siguiente y de después en la pantalla elegida. */
    val shown: List<MediaKey?> = run {
        val c = carousel
        val r = rotation
        when {
            c == null -> listOf((assignments[target] as? ScreenAssignment.Fixed)?.media, null, null)
            r == null -> List(3) { c.items.getOrNull(it) }
            else -> (listOf(Rotation.current(r)) + Rotation.upcoming(r, c.items, c.rhythm.order, 2)).let { it + List(3 - it.size) { null } }
        }
    }

    /** Segundos hasta el próximo cambio; en pausa, los que quedaban al pausar. */
    fun remainingSec(now: Long): Double {
        val c = carousel ?: return 0.0
        val total = c.rhythm.intervalMin * 60.0
        if (settings.paused && settings.pausedRemainingSec >= 0) return settings.pausedRemainingSec.toDouble()
        val last = rotation?.lastChangeAt ?: return total
        return (total - (now - last) / 1000.0).coerceIn(0.0, total)
    }

    val doubleTapOn: Boolean get() = settings.masterDoubleTap && carousel?.rhythm?.triggers?.doubleTap == true
}

internal fun buildHomeUi(i: HomeInputs, edits: Map<MediaKey, Edit>, now: Long, res: Resources, batteryPct: Double = 0.0): HomeUiState {
    val c = i.carousel
    val paused = i.settings.paused
    val total = (c?.rhythm?.intervalMin ?: 0) * 60.0
    val remaining = i.remainingSec(now)
    val problem = i.engine.problems[i.target] // el de la pantalla de esta pestaña
    val banner = when {
        !i.wallpaperActive -> Banner.NotActive
        problem == EngineProblem.NO_PERMISSION -> Banner.NoPermission
        problem == EngineProblem.NO_ITEMS && c != null -> Banner.NoItems(c.name)
        i.engine.batteryPaused -> Banner.BatteryPaused
        !paused && i.target in i.engine.pending -> Banner.PendingScreenOff
        else -> null
    }
    fun rel(offset: Int) = if (c == null) "" else res.getString(R.string.home_in, countdownLabel(remaining + offset * total))
    val myCarousels = i.carousels.map { m ->
        val lock = (i.assignments[Screen.LOCK] as? ScreenAssignment.CarouselRef)?.carouselId == m.id
        val home = (i.assignments[Screen.HOME] as? ScreenAssignment.CarouselRef)?.carouselId == m.id
        val badge = when {
            lock && home -> R.string.badge_both
            lock -> R.string.screen_lock
            home -> R.string.screen_home
            else -> null
        }
        MyCarouselUi(m.id, m.name, fondos(m.items.size), i.rotations[m.id]?.let(Rotation::current) ?: m.items.firstOrNull(), badge?.let(res::getString), badge != null)
    }
    val saver = i.settings.lowBatteryPause || i.settings.masterScreenOffOnly
    val at = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    return HomeUiState(
        target = i.target,
        live = if (paused) LiveState.PAUSED else LiveState.RUNNING,
        hero = i.shown[0], next = i.shown[1], after = i.shown[2],
        edits = edits,
        heroPos = when {
            c == null -> ""
            i.rotation != null -> positionLabel(i.rotation.index, i.rotation.bag.size)
            else -> positionLabel(0, c.items.size)
        },
        countdown = if (banner == Banner.PendingScreenOff) res.getString(R.string.countdown_pending) else countdownLabel(remaining),
        countdownLabel = res.getString(if (paused) R.string.countdown_paused else R.string.countdown_next),
        nextIn = rel(0), afterIn = rel(1),
        progress = if (total == 0.0) 0f else (1 - remaining / total).toFloat().coerceIn(0f, 1f),
        rhythmLine = c?.let { rhythmLine(it.rhythm.intervalMin, it.rhythm.order) }.orEmpty(),
        dblHint = if (i.doubleTapOn) res.getString(R.string.home_dbl_hint) else "",
        cardTitle = res.getString(if (i.target == Screen.LOCK) R.string.home_card_lock else R.string.home_card_home),
        carouselName = c?.name.orEmpty(),
        carouselMeta = c?.let { carouselMeta(it.items.size, it.rhythm.intervalMin, it.rhythm.order) }.orEmpty(),
        chips = c?.rhythm?.triggers ?: Triggers(),
        myCarousels = myCarousels,
        batteryLine = res.getString(R.string.home_battery, "≈ " + percentEs(batteryPct)) +
            if (saver) res.getString(R.string.home_battery_saver) else "",
        banner = banner,
        lockDate = lockDateShort(at.toLocalDate()),
        lockTime = clockLabel(at.toLocalTime()),
    )
}
