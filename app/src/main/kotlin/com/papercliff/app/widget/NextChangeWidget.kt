package com.papercliff.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** El widget «Siguiente fondo en…». Lo dibuja [WidgetUpdater]; el motor lo refresca en cada cambio. */
class NextChangeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // Decodifica la foto: fuera del hilo principal, y goAsync() mantiene vivo el receptor hasta terminar.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.refresh(context)
            } catch (e: Exception) {
                Log.w("PaperCliff", "No se pudo actualizar el widget", e)
            } finally {
                pending.finish()
            }
        }
    }
}
