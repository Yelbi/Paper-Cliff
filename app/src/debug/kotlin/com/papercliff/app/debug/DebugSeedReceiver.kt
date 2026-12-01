package com.papercliff.app.debug

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.util.Log
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Triggers
import com.papercliff.app.graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Solo en depuración: crea el carrusel «Prueba» con las `n` fotos más recientes, destino «Bloqueo e inicio», y recarga
 * el motor, sin pasar por la interfaz. Necesita el permiso de fotos.
 *
 * `adb shell am broadcast -n com.papercliff.app/.debug.DebugSeedReceiver --ei n 3 --ei interval 1 --ez wait false`
 *
 * `wait` va al carrusel y también al ajuste general «Cambiar solo con la pantalla apagada» (activado por defecto),
 * que si no haría esperar a cualquier carrusel.
 */
class DebugSeedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val n = intent.getIntExtra("n", 3)
        val interval = intent.getIntExtra("interval", 10)
        val wait = intent.getBooleanExtra("wait", true)
        val graph = context.graph()
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val items = newest(context, n)
                val rhythm = Rhythm(intervalMin = interval, triggers = Triggers(waitScreenOff = wait))
                val id = graph.carousels.save(Carousel(name = "Prueba", target = Target.BOTH, rhythm = rhythm, items = items))
                graph.carousels.assign(id, Target.BOTH)
                graph.settings.update { it.copy(masterScreenOffOnly = wait) }
                graph.engineHub.reload()
                Log.i(TAG, "semilla carrusel=$id fotos=${items.size} intervalo=$interval esperar=$wait")
            } catch (e: Exception) {
                Log.w(TAG, "semilla fallida", e)
            } finally {
                result.finish()
            }
        }
    }

    private fun newest(context: Context, n: Int): List<MediaKey> {
        val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val out = ArrayList<MediaKey>()
        val order = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        context.contentResolver.query(images, arrayOf(MediaStore.Images.Media._ID), null, null, order)?.use { c ->
            while (out.size < n && c.moveToNext()) out += MediaKey(ContentUris.withAppendedId(images, c.getLong(0)).toString())
        }
        return out
    }

    private companion object {
        const val TAG = "PaperCliff"
    }
}
