package com.papercliff.app.engine

import android.app.WallpaperManager
import com.papercliff.app.data.LockScreenMode

/**
 * Si el motor se ve en el bloqueo (ANIMATED) o hace falta el plan B (STATIC). «Visible con el bloqueo activo» no sirve:
 * en HyperOS ocurre durante la animación de desbloqueo (Fase 0). El emulador con «ambas» da flags 3; el POCO, flags 1
 * y un bloqueo con id propio.
 */
object LockPlacement {
    fun resolve(mode: LockScreenMode, sdkInt: Int, engineFlags: Int?, lockWallpaperId: Int): LockMode = when (mode) {
        LockScreenMode.ANIMATED -> LockMode.ANIMATED
        LockScreenMode.STATIC -> LockMode.STATIC
        LockScreenMode.AUTO -> {
            // Sin flags, -1 quiere decir que el bloqueo no tiene fondo propio y muestra el nuestro.
            val onLock = if (sdkInt >= 34 && engineFlags != null) (engineFlags and WallpaperManager.FLAG_LOCK) != 0 else lockWallpaperId == -1
            if (onLock) LockMode.ANIMATED else LockMode.STATIC
        }
    }
}
