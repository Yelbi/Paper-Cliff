package com.papercliff.app

import android.app.Application
import android.util.Log
import com.papercliff.app.share.ImportCopier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaperCliffApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        // Las fotos compartidas que ya no usa nada, en segundo plano. Un fallo solo se anota: el proceso es también el fondo.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ImportCopier(this@PaperCliffApp).cleanUp(System.currentTimeMillis()) { graph.carousels.mediaInUse() }
            } catch (e: Exception) {
                Log.w("PaperCliff", "No se pudo limpiar imported/", e)
            }
        }
    }
}
