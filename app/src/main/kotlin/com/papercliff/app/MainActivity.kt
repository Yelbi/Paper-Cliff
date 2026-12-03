package com.papercliff.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.share.ImportActivity
import com.papercliff.app.share.ImportCopier
import com.papercliff.app.ui.PaperCliffRoot
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {
    /** Fotos que llegan de otras apps (`ImportActivity`): la raíz abre la vista previa o Crear. */
    private val imports = Channel<List<MediaKey>>(Channel.CONFLATED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Al recrearse (giro, tema) la pila de navegación ya tiene la ruta: no se vuelve a abrir.
        if (savedInstanceState == null) takeImports(intent)
        val flow = imports.receiveAsFlow()
        setContent { PaperCliffRoot(flow) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeImports(intent)
    }

    private fun takeImports(i: Intent) {
        importedKeys(i, ImportCopier(this))?.let { imports.trySend(it) }
    }
}

/**
 * Las fotos que trae [i] desde `ImportActivity`. Ninguna si Android lo relanza desde Recientes: ahí repite el intent con
 * el que se creó la tarea, y la foto ya se abrió. La actividad es exportada: solo valen las copias de [copier].
 */
internal fun importedKeys(i: Intent, copier: ImportCopier): List<MediaKey>? =
    if (i.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) null
    else i.getStringArrayListExtra(ImportActivity.EXTRA_IMPORTED)?.map(::MediaKey)?.filter(copier::isCopy)?.takeIf { it.isNotEmpty() }
