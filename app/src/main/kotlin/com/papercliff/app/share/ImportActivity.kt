package com.papercliff.app.share

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.papercliff.app.MainActivity
import kotlinx.coroutines.launch

/**
 * Recibe imágenes compartidas desde otras apps (`SEND` y `SEND_MULTIPLE`), las copia mientras tiene permiso para
 * leerlas y abre Paper Cliff con ellas: una, en la vista previa; varias, en Crear. No tiene interfaz.
 */
class ImportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }
        lifecycleScope.launch {
            val keys = ImportCopier(this@ImportActivity).copy(uris, contentResolver)
            if (keys.isNotEmpty()) {
                // A la tarea de la app: si ya estaba abierta, le llega por onNewIntent.
                startActivity(
                    Intent(this@ImportActivity, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putStringArrayListExtra(EXTRA_IMPORTED, ArrayList(keys.map { it.value })),
                )
            }
            finish()
        }
    }

    companion object {
        /** Las claves `file://…` de las fotos copiadas, para `MainActivity`. */
        const val EXTRA_IMPORTED = "com.papercliff.app.IMPORTED"
    }
}
