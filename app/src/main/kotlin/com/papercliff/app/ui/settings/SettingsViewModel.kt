package com.papercliff.app.ui.settings

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papercliff.app.R
import com.papercliff.app.battery.BatteryModel
import com.papercliff.app.battery.HourUsage
import com.papercliff.app.battery.UsageMeter
import com.papercliff.app.battery.hourStart
import com.papercliff.app.core.Clock
import com.papercliff.app.core.percentEs
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.LockScreenMode
import com.papercliff.app.data.Settings
import com.papercliff.app.data.SettingsRepository
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rotation
import com.papercliff.app.domain.RotationState
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.engine.StaticLockWriter
import com.papercliff.app.media.MediaPermissions
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.tile.ChangeWallpaperTileService
import com.papercliff.app.ui.home.everySecond
import com.papercliff.app.ui.preview.mockCountdown
import com.papercliff.app.ui.theme.ThemeMode
import com.papercliff.app.widget.NextChangeWidget
import com.papercliff.app.ui.components.errorToasts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

data class Bar(val heightDp: Int, val current: Boolean)

data class PermStatus(val label: String, val value: String, val granted: Boolean)

data class SettingsUi(
    val dayPct: String = "",
    val saver: Boolean = false,
    val screenLine: String = "",
    val bars: List<Bar> = emptyList(),
    val hourLabels: List<String> = emptyList(),
    val lowOn: Boolean = false,
    val lowDesc: String = "",
    val threshold: Int = 0,
    val screenOffOnly: Boolean = false,
    val lockMode: LockScreenMode = LockScreenMode.AUTO,
    val lockModeDesc: String = "",
    val doubleTap: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val perms: List<PermStatus> = emptyList(),
    val widgetCarousel: String = "",
    val widgetImage: MediaKey? = null,
    val countdown: String = "",
)

data class PermState(val photos: Boolean, val wallpaper: Boolean, val notifications: Boolean)

enum class TileResult { ADDED, DECLINED, UNAVAILABLE }

/** Lo que Ajustes pide al sistema: se inyecta para probar el modelo sin Android. */
interface SettingsSystem {
    fun permissions(): PermState
    fun clearStaticLock()
    fun pinWidget(): Boolean
    fun requestTile(onResult: (TileResult) -> Unit)
}

private class Inputs(
    val settings: Settings,
    val carousels: List<Carousel>,
    val assignments: Map<Screen, ScreenAssignment>,
    val rotations: Map<Long, RotationState>,
    val hours: List<HourUsage>,
)

private const val HOUR_MS = 3_600_000L

/** Ajustes: la batería estimada de las últimas 24 h, el ahorro, los accesos rápidos, el bloqueo, el tema y los permisos. */
class SettingsViewModel(
    private val settings: SettingsRepository,
    carousels: CarouselRepository,
    meter: UsageMeter,
    private val engine: EngineHub,
    private val clock: Clock,
    private val res: Resources,
    private val system: SettingsSystem,
    ticks: Flow<*> = everySecond(),
) : ViewModel() {
    private val perms = MutableStateFlow<PermState?>(null)
    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()
    private val errors = errorToasts(_toasts, res)

    private val inputs = combine(
        settings.settings, carousels.observeCarousels(), carousels.observeAssignments(), carousels.observeRotations(), meter.last24h(), ::Inputs,
    )

    val ui: StateFlow<SettingsUi> = combine(inputs, perms, ticks) { i, p, _ -> build(i, p, clock.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUi())

    init { onResume() }

    /** La consulta al sistema va fuera del hilo principal; se repite al volver a la app (el usuario pudo cambiar un permiso). */
    fun onResume() { viewModelScope.launch(Dispatchers.Default + errors) { perms.value = system.permissions() } }

    /** Los ajustes que lee el motor lo recargan; el tema no (la raíz ya lo aplica). */
    private fun saveForEngine(change: (Settings) -> Settings) {
        viewModelScope.launch(errors) {
            settings.update(change)
            engine.reload()
        }
    }

    fun toggleLowBattery() = saveForEngine { it.copy(lowBatteryPause = !it.lowBatteryPause) }
    fun setThreshold(p: Int) = saveForEngine { it.copy(lowBatteryThreshold = p) }
    fun toggleScreenOffOnly() = saveForEngine { it.copy(masterScreenOffOnly = !it.masterScreenOffOnly) }
    fun toggleDoubleTap() = saveForEngine { it.copy(masterDoubleTap = !it.masterDoubleTap) }

    /** A mano a «Animada» se quita la foto fija que dejó el plan B; si falla, el sistema lo anota y se sigue. */
    fun setLockMode(m: LockScreenMode) {
        viewModelScope.launch(errors) {
            settings.update { it.copy(lockScreenMode = m) }
            if (m == LockScreenMode.ANIMATED) withContext(Dispatchers.IO) { system.clearStaticLock() }
            engine.reload()
        }
    }

    fun setTheme(t: ThemeMode) { viewModelScope.launch(errors) { settings.update { it.copy(themeMode = t) } } }

    fun addWidget() { if (!system.pinWidget()) _toasts.trySend(res.getString(R.string.settings_widget_fallback)) }

    fun addTile() {
        system.requestTile { r ->
            when (r) {
                TileResult.ADDED -> _toasts.trySend(res.getString(R.string.settings_tile_added))
                TileResult.UNAVAILABLE -> _toasts.trySend(res.getString(R.string.settings_tile_fallback))
                TileResult.DECLINED -> Unit
            }
        }
    }

    private fun build(i: Inputs, p: PermState?, now: Long): SettingsUi {
        val s = i.settings
        val pct = BatteryModel.dayPct(i.hours)
        val lock = (i.assignments[Screen.LOCK] as? ScreenAssignment.CarouselRef)?.let { ref -> i.carousels.firstOrNull { it.id == ref.carouselId } }
        val rotation = lock?.let { i.rotations[it.id] }
        fun perm(titleRes: Int, okRes: Int, ok: Boolean) =
            PermStatus(res.getString(titleRes), res.getString(if (ok) okRes else R.string.perm_allow), ok)
        val (bars, labels) = bars(i.hours, now)
        return SettingsUi(
            dayPct = "≈ " + percentEs(pct),
            saver = s.lowBatteryPause || s.masterScreenOffOnly,
            screenLine = res.getString(R.string.settings_screen_line, BatteryModel.screenMinutes(pct)),
            bars = bars, hourLabels = labels,
            lowOn = s.lowBatteryPause,
            lowDesc = if (s.lowBatteryPause) res.getString(R.string.settings_low_on, s.lowBatteryThreshold) else res.getString(R.string.settings_low_off),
            threshold = s.lowBatteryThreshold,
            screenOffOnly = s.masterScreenOffOnly,
            lockMode = s.lockScreenMode,
            lockModeDesc = res.getString(
                when (s.lockScreenMode) {
                    LockScreenMode.AUTO -> R.string.settings_lock_auto
                    LockScreenMode.ANIMATED -> R.string.settings_lock_animated
                    LockScreenMode.STATIC -> R.string.settings_lock_static
                },
            ),
            doubleTap = s.masterDoubleTap,
            theme = s.themeMode,
            perms = p?.let { listOf(perm(R.string.perm_photos_title, R.string.settings_perm_photos_ok, it.photos), perm(R.string.perm_wallpaper_title, R.string.settings_perm_wallpaper_ok, it.wallpaper), perm(R.string.perm_notifications_title, R.string.settings_perm_notifications_ok, it.notifications)) }.orEmpty(),
            widgetCarousel = lock?.name.orEmpty(),
            widgetImage = rotation?.let(Rotation::current) ?: lock?.items?.firstOrNull(),
            countdown = mockCountdown(lock, rotation?.lastChangeAt, now),
        )
    }

    /** 24 barras, de la hora siguiente a la actual de ayer hasta la actual; sin fila, 0. Altura `6 + v×5`, `v = round(9·pct/máx)`. */
    private fun bars(hours: List<HourUsage>, now: Long): Pair<List<Bar>, List<String>> {
        val cur = hourStart(now)
        val cpu = hours.associate { it.hourStart to it.cpuMs }
        val slots = (23 downTo 0).map { cur - it * HOUR_MS }
        val pct = slots.map { BatteryModel.estimatePct(cpu[it] ?: 0) }
        val max = pct.max()
        val bars = pct.mapIndexed { n, v ->
            val level = if (max <= 0.0) 0 else (9 * v / max).roundToInt().let { r -> if (v > 0) maxOf(r, 1) else r }
            Bar(6 + level * 5, current = n == 23)
        }
        val zone = ZoneId.systemDefault()
        val labels = listOf(0, 6, 12, 18).map { Instant.ofEpochMilli(slots[it]).atZone(zone).hour.toString().padStart(2, '0') + ":00" } + res.getString(R.string.settings_now)
        return bars to labels
    }
}

/** Lo de verdad: permisos, foto fija, widget y mosaico. Cualquier fallo del sistema acaba en el aviso de respaldo. */
class AndroidSettingsSystem(private val context: Context) : SettingsSystem {
    override fun permissions() = PermState(
        photos = MediaPermissions.required(Build.VERSION.SDK_INT).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED },
        wallpaper = LiveWallpaper.isActive(context),
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
    )

    override fun clearStaticLock() { StaticLockWriter(context).clear() }

    override fun pinWidget(): Boolean = try {
        val m = AppWidgetManager.getInstance(context)
        m.isRequestPinAppWidgetSupported && m.requestPinAppWidget(ComponentName(context, NextChangeWidget::class.java), null, null)
    } catch (_: Exception) {
        false
    }

    override fun requestTile(onResult: (TileResult) -> Unit) {
        if (Build.VERSION.SDK_INT < 33) return onResult(TileResult.UNAVAILABLE)
        try {
            context.getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(context, ChangeWallpaperTileService::class.java),
                context.getString(R.string.settings_tile_name),
                Icon.createWithResource(context, R.mipmap.ic_launcher),
                ContextCompat.getMainExecutor(context),
            ) { code ->
                onResult(
                    when (code) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED, StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> TileResult.ADDED
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> TileResult.DECLINED
                        else -> TileResult.UNAVAILABLE
                    },
                )
            }
        } catch (_: Exception) {
            onResult(TileResult.UNAVAILABLE)
        }
    }
}
