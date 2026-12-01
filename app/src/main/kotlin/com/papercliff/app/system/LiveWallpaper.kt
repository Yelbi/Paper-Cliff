package com.papercliff.app.system

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.papercliff.app.engine.PaperCliffWallpaperService

object LiveWallpaper {
    fun isSupported(pm: PackageManager): Boolean = pm.hasSystemFeature(PackageManager.FEATURE_LIVE_WALLPAPER)

    private fun component(context: Context) = ComponentName(context, PaperCliffWallpaperService::class.java)

    /** Si el fondo animado de la app es el que está puesto. */
    fun isActive(context: Context): Boolean =
        WallpaperManager.getInstance(context).wallpaperInfo?.component == component(context)

    /** Abre directamente la vista previa de Android con nuestro fondo animado. */
    fun chooserIntent(context: Context): Intent =
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component(context))
}
