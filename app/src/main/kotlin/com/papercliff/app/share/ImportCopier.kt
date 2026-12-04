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
 * recibe, y el fondo las necesita siempre. Cada archivo, como mucho [maxBytes]: `ImportActivity` es exportada y otra
 * app podría mandar un flujo sin fin.
 */
class ImportCopier(context: Context, private val maxBytes: Long = 50L * 1024 * 1024) {
    private val dir = File(context.applicationContext.filesDir, "imported")

    /**
     * Copia cada imagen a `filesDir/imported/<uuid>.<ext>` y devuelve sus claves `file://…`, en el mismo orden. Se salta
     * lo que no sea una imagen (tipo `image/…`) según quien la comparte, lo que no se pueda leer y lo que pase del tope.
     */
    suspend fun copy(uris: List<Uri>, resolver: ContentResolver): List<MediaKey> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        uris.mapNotNull { uri ->
            val type = runCatching { resolver.getType(uri) }.getOrNull()
            if (type == null || !type.startsWith("image/")) return@mapNotNull null
            // La extensión sale de la tabla del sistema, nunca del texto que manda la otra app.
            val out = File(dir, "${UUID.randomUUID()}.${MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "img"}")
            try {
                checkNotNull(resolver.openInputStream(uri)) { "Sin contenido" }.use { input ->
                    out.outputStream().use { o ->
                        val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            check(total <= maxBytes) { "Pasa de $maxBytes bytes" }
                            o.write(buf, 0, n)
                        }
                    }
                }
                MediaKey(Uri.fromFile(out).toString())
            } catch (e: Exception) { // sin permiso, borrada, cortada o demasiado grande: no se importa ni queda a medias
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

    /**
     * Borra las copias de más de 24 h (lo que protege una vista previa abierta) que no están en [inUse]. Solo lo consulta
     * si hay alguna así. Ante la duda se conserva: si [inUse] falla, el fallo sale y no se borra nada; y se compara por
     * nombre (un uuid), no por la ruta entera.
     */
    suspend fun cleanUp(now: Long, inUse: suspend () -> Set<MediaKey>) = withContext(Dispatchers.IO) {
        val old = dir.listFiles().orEmpty().filter { now - it.lastModified() > DAY_MS }
        if (old.isEmpty()) return@withContext
        val used = inUse().mapTo(HashSet()) { it.value.substringAfterLast('/') }
        for (f in old) if (f.name !in used) f.delete()
    }

    private companion object {
        const val TAG = "PaperCliff"
        const val DAY_MS = 24 * 3_600_000L
    }
}
