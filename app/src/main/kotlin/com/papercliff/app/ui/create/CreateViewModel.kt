package com.papercliff.app.ui.create

import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papercliff.app.R
import com.papercliff.app.core.carouselMeta
import com.papercliff.app.core.intervalLabel
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.domain.AlbumRef
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Transition
import com.papercliff.app.domain.TriggerKind
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.media.Album
import com.papercliff.app.media.MediaAccess
import com.papercliff.app.media.MediaRepository
import com.papercliff.app.ui.components.errorToasts
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class CreateUi(
    val step: Int,
    val editing: Boolean,
    val kicker: String,
    val title: String,
    val sub: String,
    val albums: List<Album>,
    val album: AlbumRef?,
    val wholeAlbum: Boolean,
    val grid: List<MediaKey>,
    val selection: List<MediaKey>,
    val rhythm: Rhythm,
    val target: Target,
    val name: String,
    val blurOnHome: Boolean,
    val summary: String,
    val footNote: String,
    val nextLabel: String,
    val nextEnabled: Boolean,
    val homeCarouselName: String?,
)

/**
 * Crear (`editId == null`) o editar un carrusel en tres pasos. Con [preselected] la cuadrícula empieza con esas fotos,
 * ya marcadas. Toda la lectura de la galería y de la base de datos pasa por repositorios suspendidos.
 */
class CreateViewModel(
    private val editId: Long?,
    preselected: List<MediaKey>,
    private val media: MediaRepository,
    private val carousels: CarouselRepository,
    private val engine: EngineHub,
    private val res: Resources,
) : ViewModel() {
    /** Solo con acceso parcial a la galería; se muestra encima de la cuadrícula del paso 1. */
    var partialNotice: String? by mutableStateOf(null)
        private set

    /** Primera foto del carrusel que sigue en el inicio, para la miniatura de «Uno distinto en cada una». */
    var homeCover: MediaKey? by mutableStateOf(null)
        private set

    private val _done = Channel<String>(Channel.BUFFERED)
    val done: Flow<String> = _done.receiveAsFlow()
    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()
    private val errors = errorToasts(_toasts, res)

    private var step = if (editId != null) 2 else 1
    private var albums = emptyList<Album>()
    private var album: AlbumRef? = null
    private var whole = false
    private var grid = preselected
    // Selección manual, en el orden de los toques; con «todo el álbum» manda el álbum entero.
    private var manual = preselected
    private var rhythm = Rhythm()
    private var target = Target.DISTINCT
    private var initialTarget = Target.DISTINCT
    private var typedName: String? = null
    private var editName = ""
    private var blur = false
    private var homeName: String? = null
    private var saving = false
    private var gridJob: Job? = null

    private val _ui = MutableStateFlow(build())
    val ui: StateFlow<CreateUi> = _ui

    init {
        viewModelScope.launch(errors) {
            partialNotice = if (media.access() == MediaAccess.PARTIAL) res.getString(R.string.create_partial_notice) else null
            albums = media.albums()
            if (editId == null && album == null && grid.isEmpty()) albums.firstOrNull()?.let { pickAlbum(it.ref) } else publish()
        }
        viewModelScope.launch(errors) { loadScreens() }
    }

    private suspend fun loadScreens() {
        val all = carousels.observeCarousels().first()
        val assignments = carousels.observeAssignments().first()
        val home = (assignments[Screen.HOME] as? ScreenAssignment.CarouselRef)?.carouselId?.takeIf { it != editId }?.let { id -> all.firstOrNull { it.id == id } }
        homeName = home?.name
        homeCover = home?.items?.firstOrNull()
        // Sin carrusel en el inicio, con «Uno distinto en cada una» el inicio se quedaría sin fondo: el nuevo va a las dos.
        if (editId == null && home == null) target = Target.BOTH
        val c = editId?.let { id -> all.firstOrNull { it.id == id } } ?: return publish()
        editName = c.name
        typedName = c.name
        rhythm = c.rhythm
        blur = c.blurOnHome
        // El destino guardado con el carrusel manda; las asignaciones pueden cambiar desde Inicio sin tocarlo.
        target = c.target
        initialTarget = target
        grid = c.items
        manual = c.items
        album = c.album
        whole = c.album != null
        publish()
        c.album?.let { loadGrid(it) }
    }

    private fun defaultName(): String =
        if (whole && album != null) albums.firstOrNull { it.ref == album }?.name ?: (album as? AlbumRef.Bucket)?.name ?: res.getString(R.string.create_default_name)
        else res.getString(R.string.create_default_name)

    private fun selection() = if (whole) grid else manual

    private fun build(): CreateUi {
        val sel = selection()
        val editing = editId != null
        return CreateUi(
            step = step,
            editing = editing,
            kicker = if (editing) res.getString(R.string.create_kicker_edit, editName) else res.getString(R.string.create_kicker_new, step),
            title = res.getString(
                when (step) {
                    1 -> if (editing) R.string.create_title_photos_edit else R.string.create_title_photos_new
                    2 -> R.string.create_title_rhythm
                    else -> R.string.create_title_target
                },
            ),
            sub = res.getString(
                when (step) {
                    1 -> if (editing) R.string.create_sub_photos_edit else R.string.create_sub_photos_new
                    2 -> R.string.create_sub_rhythm
                    else -> R.string.create_sub_target
                },
            ),
            albums = albums,
            album = album,
            wholeAlbum = whole,
            grid = grid,
            selection = sel,
            rhythm = rhythm,
            target = target,
            name = typedName ?: defaultName(),
            blurOnHome = blur,
            summary = carouselMeta(sel.size, rhythm.intervalMin, rhythm.order),
            footNote = when (step) {
                1 -> res.getQuantityString(R.plurals.create_selected, sel.size, sel.size)
                2 -> res.getString(R.string.create_every, intervalLabel(rhythm.intervalMin))
                else -> ""
            },
            nextLabel = res.getString(if (step < 3) R.string.create_next else if (editing) R.string.create_save else R.string.create_finish),
            nextEnabled = sel.isNotEmpty() && !saving,
            homeCarouselName = homeName,
        )
    }

    private fun publish() { _ui.value = build() }

    private fun loadGrid(ref: AlbumRef) {
        gridJob?.cancel()
        gridJob = viewModelScope.launch(errors) {
            // Sin permiso, la galería lanza SecurityException.
            grid = try { media.items(ref) } catch (_: SecurityException) { _toasts.trySend(res.getString(R.string.banner_no_permission)); emptyList() }
            publish()
        }
    }

    fun pickAlbum(ref: AlbumRef) { album = ref; whole = false; publish(); loadGrid(ref) }

    fun toggleWholeAlbum() { if (album == null) return; whole = !whole; publish() }

    fun toggle(m: MediaKey) {
        if (whole) { whole = false; manual = grid - m } else manual = if (m in manual) manual - m else manual + m
        publish()
    }

    fun setInterval(min: Int) { rhythm = rhythm.copy(intervalMin = min); publish() }
    fun setOrder(o: Order) { rhythm = rhythm.copy(order = o); publish() }
    fun setTransition(t: Transition) { rhythm = rhythm.copy(transition = t); publish() }

    fun toggleTrigger(t: TriggerKind) {
        val tr = rhythm.triggers
        rhythm = rhythm.copy(
            triggers = when (t) {
                TriggerKind.UNLOCK -> tr.copy(unlock = !tr.unlock)
                TriggerKind.DOUBLE_TAP -> tr.copy(doubleTap = !tr.doubleTap)
                TriggerKind.CHARGE -> tr.copy(charge = !tr.charge)
                TriggerKind.WAIT_SCREEN_OFF -> tr.copy(waitScreenOff = !tr.waitScreenOff)
            },
        )
        publish()
    }

    fun setTarget(t: Target) { target = t; publish() }
    fun setName(n: String) { typedName = n; publish() }
    fun toggleBlurOnHome() { blur = !blur; publish() }

    fun back() { if (step > 1) { step--; publish() } }

    fun next() {
        if (!_ui.value.nextEnabled) return
        if (step < 3) { step++; publish() } else finish()
    }

    private fun finish() {
        saving = true
        publish()
        viewModelScope.launch(errors) {
            val items = selection()
            val name = (typedName ?: defaultName()).trim().ifEmpty { res.getString(R.string.create_default_name) }
            try {
                val id = carousels.save(
                    Carousel(
                        id = editId ?: 0, name = name, target = target, rhythm = rhythm, blurOnHome = blur,
                        album = if (whole) album else null,
                        // Los de álbum también guardan la lista: la usan los contadores de Inicio.
                        items = items,
                    ),
                )
                // Al editar, la asignación solo se toca si el usuario cambió el destino: reasignar congelaría la otra pantalla.
                if (editId == null || target != initialTarget) carousels.assign(id, target)
            } catch (e: Exception) {
                saving = false // se puede volver a intentar
                publish()
                if (e !is SecurityException) throw e // la cancelación sigue su curso; otro fallo lo avisa `errors`
                _toasts.trySend(res.getString(R.string.banner_no_permission))
                return@launch
            }
            engine.reload()
            _done.send(
                if (editId != null) res.getString(R.string.create_toast_updated, name)
                else res.getString(R.string.create_toast_applied, name, intervalLabel(rhythm.intervalMin)),
            )
        }
    }

    fun delete() {
        val id = editId ?: return
        viewModelScope.launch(errors) {
            carousels.delete(id)
            engine.reload()
            _done.send(res.getString(R.string.create_toast_deleted, editName))
        }
    }
}
