package com.papercliff.sonda

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro de la sonda: archivo en filesDir (rota a los 2 MB) y logcat con la etiqueta «Sonda». */
object SondaLog {
    private const val TAG = "Sonda"
    private const val MAX_BYTES = 2L * 1024 * 1024
    private val lock = Any()
    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun file(context: Context): File = File(context.applicationContext.filesDir, "sonda.log")

    fun write(context: Context, line: String) {
        Log.i(TAG, line)
        synchronized(lock) {
            val f = file(context)
            if (f.length() > MAX_BYTES) {
                val old = File(f.parentFile, "sonda.1.log")
                old.delete()
                f.renameTo(old)
            }
            f.appendText("${stamp.format(Date())} $line\n")
        }
    }

    fun tail(context: Context, max: Int): List<String> = synchronized(lock) {
        val f = file(context)
        if (!f.exists()) emptyList() else f.readLines().takeLast(max)
    }

    fun clear(context: Context) = synchronized(lock) {
        file(context).delete()
        File(file(context).parentFile, "sonda.1.log").delete()
    }
}
