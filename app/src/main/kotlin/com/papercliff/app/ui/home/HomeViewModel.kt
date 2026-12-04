package com.papercliff.app.ui.home

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papercliff.app.R
import com.papercliff.app.core.Clock
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.SettingsRepository
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.ui.components.errorToasts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil

internal fun everySecond(): Flow<Unit> = flow { while (true) { emit(Unit); delay(1_000) } }

/**
 * Combina carruseles, asignaciones, rotaciones, ajustes, estado del motor y un reloj de 1 s. El reloj solo corre
 * mientras alguien recoge [state] (la pantalla visible: la interfaz recoge con el ciclo de vida).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val carousels: CarouselRepository,
    private val edits: EditRepository,
    private val settings: SettingsRepository,
    private val engine: EngineHub,
    private val clock: Clock,
    private val res: Resources,
    private val isWallpaperActive: () -> Boolean,
    ticks: Flow<*> = everySecond(),
    /** La batería estimada de las últimas 24 h (%), la misma cifra que enseña Ajustes. */
    batteryPct: Flow<Double> = flowOf(0.0),
) : ViewModel() {
    private val target = MutableStateFlow(Screen.LOCK)
    private val wallpaperActive = MutableStateFlow(true)
    private var latest: HomeInputs? = null
    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()
    private val errors = errorToasts(_toasts, res)

    private val data = combine(
        carousels.observeCarousels(), carousels.observeAssignments(), carousels.observeRotations(), settings.settings, engine.status,
    ) { c, a, r, s, e -> HomeInputs(c, a, r, s, e, Screen.LOCK, true) }

    private val inputs = combine(data, target, wallpaperActive) { d, t, w -> d.copy(target = t, wallpaperActive = w) }
        .onEach { latest = it }
        .flatMapLatest { i -> editsOf(i.shown).map { i to it } }

    val state: StateFlow<HomeUiState> = combine(inputs, ticks, batteryPct) { (i, e), _, pct -> buildHomeUi(i, e, clock.now(), res, pct) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Initial)

    init { onResume() }

    private fun editsOf(keys: List<MediaKey?>): Flow<Map<MediaKey, Edit>> {
        val shown = keys.filterNotNull().distinct()
        return if (shown.isEmpty()) flowOf(emptyMap()) else combine(shown.map { k -> edits.observe(k).map { k to it } }) { it.toMap() }
    }

    /** La consulta al sistema va fuera del hilo principal. */
    fun onResume() { viewModelScope.launch(Dispatchers.Default + errors) { wallpaperActive.value = isWallpaperActive() } }

    fun setTarget(s: Screen) { target.value = s }

    /** Al pausar guarda los segundos que quedaban; al reanudar, la cuenta sigue desde ahí (la otra pantalla vuelve a empezar). */
    fun togglePause() {
        viewModelScope.launch(errors) {
            val i = latest ?: return@launch
            val now = clock.now()
            if (!i.settings.paused) {
                settings.update { it.copy(paused = true, pausedRemainingSec = ceil(i.remainingSec(now)).toInt()) }
            } else {
                i.carousel?.let { c ->
                    val left = i.settings.pausedRemainingSec
                    if (left >= 0) carousels.resetClock(setOf(c.id), at = now - (c.rhythm.intervalMin * 60 - left) * 1_000L)
                    carousels.resetClock(i.assignments.values.mapNotNull { (it as? ScreenAssignment.CarouselRef)?.carouselId }.toSet() - c.id)
                }
                settings.update { it.copy(paused = false, pausedRemainingSec = -1) }
            }
            engine.reload()
        }
    }

    /** El carrusel de la pantalla elegida, para editarlo. */
    fun editId(): Long? = latest?.carousel?.id

    fun skip() { engine.skip(setOf(target.value)) }

    fun toggleTrigger(t: TriggerKind) {
        viewModelScope.launch(errors) {
            val c = latest?.carousel ?: return@launch
            val tr = c.rhythm.triggers
            val new = when (t) {
                TriggerKind.UNLOCK -> tr.copy(unlock = !tr.unlock)
                TriggerKind.DOUBLE_TAP -> tr.copy(doubleTap = !tr.doubleTap)
                TriggerKind.CHARGE -> tr.copy(charge = !tr.charge)
                TriggerKind.WAIT_SCREEN_OFF -> tr.copy(waitScreenOff = !tr.waitScreenOff)
            }
            // `save` consulta la galería si el carrusel es de un álbum: sin permiso lanza SecurityException.
            try { carousels.save(c.copy(rhythm = c.rhythm.copy(triggers = new))) } catch (_: SecurityException) { noPermissionToast(); return@launch }
            engine.reload()
        }
    }

    fun pickCarousel(id: Long) {
        viewModelScope.launch(errors) {
            val i = latest ?: return@launch
            val name = i.carousels.firstOrNull { it.id == id }?.name ?: return@launch
            try { carousels.assignScreen(i.target, id) } catch (_: SecurityException) { noPermissionToast(); return@launch }
            engine.reload()
            val where = res.getString(if (i.target == Screen.LOCK) R.string.where_lock else R.string.where_home)
            _toasts.trySend(res.getString(R.string.toast_rotates, name, where))
        }
    }

    private fun noPermissionToast() { _toasts.trySend(res.getString(R.string.banner_no_permission)) }

    fun heroDoubleTap() {
        val i = latest ?: return
        if (i.doubleTapOn) {
            engine.skip(setOf(i.target))
            _toasts.trySend(res.getString(R.string.toast_skipped))
        } else {
            _toasts.trySend(res.getString(R.string.toast_dbl_hint))
        }
    }
}
