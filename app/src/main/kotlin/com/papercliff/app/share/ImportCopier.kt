package com.papercliff.app.share

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copia a la app las imágenes compartidas desde otras apps: el permiso para leerlas caduca con la actividad que las
 * recibe, y el fondo las necesita siempre.
 */
class ImportCopier(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "imported")

    /**
     * Copia cada imagen a `filesDir/imported/<uuid>.<ext>` y devuelve sus claves `file://…`, en el mismo orden. Se salta
     * lo que no sea una imagen (tipo `image/…`) según quien la comparte, y lo que no se pueda leer.
     */
    suspend fun copy(uris: List<Uri>, resolver: ContentResolver): List<MediaKey> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        uris.mapNotNull { uri ->
            val type = runCatching { resolver.getType(uri) }.getOrNull()
            if (type == null || !type.startsWith("image/")) return@mapNotNull null
            // La extensión sale de la tabla del sistema, nunca del texto que manda la otra app.
            val out = File(dir, "${UUID.randomUUID()}.${MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "img"}")
            try {
                checkNotNull(resolver.openInputStream(uri)) { "Sin contenido" }.use { input -> out.outputStream().use { input.copyTo(it) } }
                MediaKey(Uri.fromFile(out).toString())
            } catch (e: Exception) { // sin permiso, borrada o cortada a medias: no se importa
                Log.w(TAG, "No se pudo importar $uri", e)
                out.delete()
                null
            }
        }
    }

    /** Si [key] es una de estas copias: lo único que la app acepta de un intent, que otra app puede mandar con cualquier clave. */
    fun isCopy(key: MediaKey): Boolean = runCatching {
        val uri = Uri.parse(key.value)
        uri.scheme == "file" && File(uri.path!!).canonicalFile.parentFile == dir.canonicalFile
    }.getOrDefault(false)

    private companion object {
        const val TAG = "PaperCliff"
    }
}
