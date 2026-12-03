package com.papercliff.app.notify

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.papercliff.app.graph
import com.papercliff.app.system.LiveWallpaper
import com.papercliff.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Se encola al irse el último motor: si un minuto después Paper Cliff no es el fondo, avisa. */
class WallpaperCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // El motor ya no está: el widget debe decir que no es el fondo (no hay otro aviso que lo refresque).
        try { WidgetUpdater.refresh(applicationContext) } catch (e: Exception) { Log.w("PaperCliff", "No se pudo actualizar el widget", e) }
        if (!LiveWallpaper.isActive(applicationContext) && applicationContext.graph().settings.settings.first().onboardingDone) {
            Alerts.notActive(applicationContext)
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "comprobar-fondo"

        /** Con REPLACE y 60 s: si el motor se fue porque se vuelve a aplicar Paper Cliff, al comprobar ya está activo. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NAME, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WallpaperCheckWorker>().setInitialDelay(60, TimeUnit.SECONDS).build(),
            )
        }
    }
}
