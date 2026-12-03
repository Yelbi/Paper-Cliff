package com.papercliff.app.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.papercliff.app.graph
import com.papercliff.app.system.LiveWallpaper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Se encola al irse el último motor: si un minuto después Paper Cliff no es el fondo, avisa. */
class WallpaperCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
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
