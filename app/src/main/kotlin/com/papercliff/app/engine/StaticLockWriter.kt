package com.papercliff.app.engine

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.util.Log

/**
 * Plan B del bloqueo: una foto fija con `setBitmap(…, FLAG_LOCK)`, para los teléfonos que no muestran ahí un fondo
 * animado de terceros (HyperOS). El motor la escribe al apagarse la pantalla. Nunca lanza: un fallo aquí no puede
 * tumbar el fondo del inicio.
 */
class StaticLockWriter(context: Context) {
    private val wm = WallpaperManager.getInstance(context.applicationContext)

    fun write(b: Bitmap): Boolean = try {
        wm.setBitmap(b, null, true, WallpaperManager.FLAG_LOCK) != 0
    } catch (t: Throwable) {
        Log.w(TAG, "No se pudo escribir la foto fija del bloqueo", t)
        false
    }

    /** Quita la foto fija: el bloqueo vuelve a mostrar el fondo animado (si el sistema lo permite). */
    fun clear(): Boolean = try {
        wm.clear(WallpaperManager.FLAG_LOCK)
        true
    } catch (t: Throwable) {
        Log.w(TAG, "No se pudo quitar la foto fija del bloqueo", t)
        false
    }

    private companion object {
        const val TAG = "PaperCliff"
    }
}
