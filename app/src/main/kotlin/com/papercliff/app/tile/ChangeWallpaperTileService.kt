package com.papercliff.app.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.papercliff.app.MainActivity
import com.papercliff.app.R
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.graph
import com.papercliff.app.system.LiveWallpaper
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** «Cambiar fondo» en Ajustes rápidos: cambia los dos fondos, o abre la app si Paper Cliff no es el fondo. */
class ChangeWallpaperTileService : TileService() {
    private val scope = MainScope()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onStartListening() {
        val active = LiveWallpaper.isActive(this)
        qsTile?.let {
            it.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            it.subtitle = if (active) "" else getString(R.string.tile_inactive)
            it.updateTile()
        }
        if (!active) return
        scope.launch {
            val g = graph()
            val ref = g.carousels.observeAssignments().first()[Screen.LOCK] as? ScreenAssignment.CarouselRef
            val name = ref?.let { g.carousels.get(it.carouselId) }?.name ?: return@launch
            qsTile?.let { it.subtitle = name; it.updateTile() }
        }
    }

    override fun onClick() = onTileClick(LiveWallpaper.isActive(this), skip = { graph().engineHub.skip() }, openApp = ::openApp)

    @Suppress("DEPRECATION") // la versión con Intent lanza UnsupportedOperationException desde API 34 (targetSdk 34+)
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            startActivityAndCollapse(intent)
        }
    }

    internal companion object {
        fun onTileClick(active: Boolean, skip: () -> Unit, openApp: () -> Unit) = if (active) skip() else openApp()
    }
}
