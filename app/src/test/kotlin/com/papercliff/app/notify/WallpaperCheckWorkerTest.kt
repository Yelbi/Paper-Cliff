package com.papercliff.app.notify

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.papercliff.app.graph
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class WallpaperCheckWorkerTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val nm get() = ctx.getSystemService(NotificationManager::class.java)

    @Test fun notActive_postsNotification() = runTest {
        ctx.graph().settings.update { it.copy(onboardingDone = true) }
        val r = TestListenableWorkerBuilder<WallpaperCheckWorker>(ctx).build().doWork()
        assertEquals(ListenableWorker.Result.success(), r)
        assertEquals("Paper Cliff dejó de ser tu fondo", shadowOf(nm).allNotifications.single().extras.getString(Notification.EXTRA_TITLE))
    }

    @Test fun beforeOnboarding_postsNothing() = runTest {
        TestListenableWorkerBuilder<WallpaperCheckWorker>(ctx).build().doWork()
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }
}
