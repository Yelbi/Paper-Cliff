package com.papercliff.app.ui.preview

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papercliff.app.R
import com.papercliff.app.core.Clock
import com.papercliff.app.core.clockLabel
import com.papercliff.app.core.countdownLabel
import com.papercliff.app.core.lockDateLong
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.engine.blurPx
import com.papercliff.app.ui.home.everySecond
import com.papercliff.app.ui.components.errorToasts
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

enum class PreviewTool(val label: String, val icon: String) { FRAME("Encuadre", "crop"), FILTERS("Filtros", "photo_filter"), BLUR("Desenfoque", "blur_on") }

enum class ApplyTarget(val label: String, val icon: String) {
    LOCK("Pantalla de bloqueo", "lock"), HOME("Pantalla de inicio", "home"), BOTH("Ambas pantallas", "phone_android"),
}

data class PreviewUi(
    val media: MediaKey,
    val mode: Screen,
    val tool: PreviewTool,
    val edit: Edit,
    val sheetOpen: Boolean,
    val applyOpen: Boolean,
    val applyTarget: ApplyTarget,
    val keep: Boolean,
    val keepEnabled: Boolean,
    val keepLabel: String,
    val frameHint: String,
    /** Lo que dibuja la superficie: [edit] y, en el inicio con «Desenfocar en el inicio», el desenfoque del motor. */
    val spec: PreviewSpec = PreviewSpec(media, edit),
)

/** Lo que enseñan las maquetas: el reloj del bloqueo y la tarjeta del inicio, con el carrusel del bloqueo (como el widget). */
data class PreviewMock(val lockDate: String, val lockTime: String, val carouselName: String, val countdown: String)

/**
 * Vista previa de [media] con su edición guardada, que solo se guarda al aplicar. Lee una vez, al abrir, la edición y
 * el carrusel de cada pantalla (para «Añadir también a «…»» y la tarjeta del inicio).
 */
class PreviewViewModel(
    private val media: MediaKey,
    private val carousels: CarouselRepository,
    private val edits: EditRepository,
    private val engine: EngineHub,
    private val clock: Clock,
    private val res: Resources,
) : ViewModel() {
    private var lock: Carousel? = null
    private var home: Carousel? = null
    private var lockChangedAt: Long? = null
    private var keepWanted = true
    private var applying = false
    private val loaded = MutableStateFlow(false)

    private val _ui = MutableStateFlow(
        PreviewUi(media, Screen.LOCK, PreviewTool.FILTERS, Edit(), true, false, ApplyTarget.BOTH, false, false, "", "").derived(),
    )
    val ui: StateFlow<PreviewUi> = _ui

    /** Se recalcula cada segundo mientras se ve: la hora del bloqueo y la cuenta atrás de la tarjeta. */
    val mock: StateFlow<PreviewMock> = combine(loaded, everySecond()) { _, _ -> mockAt(clock.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), mockAt(clock.now()))

    private val _done = Channel<String>(Channel.BUFFERED)

    /** El aviso de «aplicado»: la pantalla lo enseña y vuelve a Inicio. */
    val done: Flow<String> = _done.receiveAsFlow()
    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()
    private val errors = errorToasts(_toasts, res)

    private val loading = viewModelScope.launch(errors) {
        val saved = edits.get(media)
        val all = carousels.observeCarousels().first()
        val assigned = carousels.observeAssignments().first()
        fun on(s: Screen) = (assigned[s] as? ScreenAssignment.CarouselRef)?.let { ref -> all.firstOrNull { it.id == ref.carouselId } }
        lock = on(Screen.LOCK)
        home = on(Screen.HOME)
        lockChangedAt = lock?.let { carousels.observeRotations().first()[it.id]?.lastChangeAt }
        update { copy(edit = saved) }
        loaded.value = true
    }

    fun setMode(s: Screen) = update { copy(mode = s) }
    fun setTool(t: PreviewTool) = update { copy(tool = t) }
    fun setZoom(p: Int) = update { copy(edit = edit.copy(zoomPct = p.coerceIn(100, 200))) }

    /** Lo arrastrado entre el ancho de la vista (también en vertical), como `pvMove`: 100 / ancho × 1,6 por píxel. */
    fun pan(dxFraction: Float, dyFraction: Float) = update {
        copy(edit = edit.copy(panX = (edit.panX - dxFraction * 160f).coerceIn(0f, 100f), panY = (edit.panY - dyFraction * 160f).coerceIn(0f, 100f)))
    }

    fun setFilter(f: FilterName) = update { copy(edit = edit.copy(filter = f)) }
    fun setBlur(px: Int) = update { copy(edit = edit.copy(blurPx = px.coerceIn(0, 24))) }
    fun setDim(pct: Int) = update { copy(edit = edit.copy(dimPct = pct.coerceIn(0, 60))) }
    fun toggleSheet() = update { copy(sheetOpen = !sheetOpen) }
    fun openApply() = update { copy(applyOpen = true) }
    fun closeApply() = update { copy(applyOpen = false) }
    fun setApplyTarget(t: ApplyTarget) = update { copy(applyTarget = t) }

    fun toggleKeep() {
        if (!_ui.value.keepEnabled) return
        keepWanted = !keepWanted
        update { this }
    }

    /** Guarda la edición (con el atenuado), pone la foto en las pantallas elegidas y avisa al motor. Devuelve el aviso. */
    suspend fun apply(): String {
        loading.join()
        val u = _ui.value
        edits.put(media, u.edit)
        val screens = when (u.applyTarget) {
            ApplyTarget.LOCK -> setOf(Screen.LOCK)
            ApplyTarget.HOME -> setOf(Screen.HOME)
            ApplyTarget.BOTH -> setOf(Screen.LOCK, Screen.HOME)
        }
        carousels.applyMedia(media, screens, u.keep)
        engine.reload()
        val where = res.getString(
            when (u.applyTarget) {
                ApplyTarget.LOCK -> R.string.apply_where_lock
                ApplyTarget.HOME -> R.string.apply_where_home
                ApplyTarget.BOTH -> R.string.apply_where_both
            },
        )
        return res.getString(if (u.keep) R.string.apply_done_keep else R.string.apply_done_temp, where)
    }

    /** «Aplicar» de la hoja. Con un carrusel de álbum y sin permiso de fotos, `applyMedia` lanza `SecurityException`. */
    fun confirmApply() {
        if (applying) return
        applying = true
        viewModelScope.launch(errors) {
            try {
                _done.send(apply())
            } catch (_: SecurityException) {
                _toasts.send(res.getString(R.string.banner_no_permission))
            } finally {
                applying = false
            }
        }
    }

    private fun update(change: PreviewUi.() -> PreviewUi) = _ui.update { it.change().derived() }

    /**
     * «Añadir también» va al carrusel del inicio si el destino es el inicio y, si no, al del bloqueo; no a uno de álbum
     * entero. En el inicio, la superficie se dibuja con el desenfoque del motor; los deslizadores siguen con [PreviewUi.edit].
     */
    private fun PreviewUi.derived(): PreviewUi {
        val c = if (applyTarget == ApplyTarget.HOME) home else lock
        val enabled = c != null && c.album == null
        return copy(
            keep = keepWanted && enabled,
            keepEnabled = enabled,
            keepLabel = c?.let { res.getString(R.string.apply_keep, it.name) } ?: res.getString(R.string.apply_keep_none),
            frameHint = res.getString(if (edit.zoomPct > 100) R.string.preview_hint_drag else R.string.preview_hint_zoom),
            spec = PreviewSpec(media, if (mode == Screen.HOME) edit.copy(blurPx = blurPx(edit, home?.blurOnHome == true)) else edit),
        )
    }

    // shortcut: la rotación se lee al abrir y no cuenta la pausa ni «Esperar» (Inicio sí); si la tarjeta deja de ser
    // una maqueta, usar el cálculo de Inicio (`HomeInputs.remainingSec`).
    private fun mockAt(now: Long): PreviewMock {
        val at = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
        return PreviewMock(lockDateLong(at.toLocalDate()), clockLabel(at.toLocalTime()), lock?.name.orEmpty(), mockCountdown(lock, lockChangedAt, now))
    }
}

/** Lo que falta para el próximo cambio del carrusel del bloqueo, sin contar pausas ni «Esperar»; 0 sin carrusel. */
internal fun mockRemainingSec(lock: Carousel?, changedAt: Long?, now: Long): Double {
    val total = (lock?.rhythm?.intervalMin ?: 0) * 60.0
    return changedAt?.let { (total - (now - it) / 1000.0).coerceIn(0.0, total) } ?: total
}

/** La cuenta atrás de la tarjeta del carrusel del bloqueo (vista previa y Ajustes); vacía sin carrusel. */
internal fun mockCountdown(lock: Carousel?, changedAt: Long?, now: Long): String =
    if (lock == null) "" else countdownLabel(mockRemainingSec(lock, changedAt, now))
