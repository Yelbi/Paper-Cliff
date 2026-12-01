package com.papercliff.app

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.pm.PackageManager.FEATURE_LIVE_WALLPAPER
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    // Robolectric no trae activada la función de fondos animados.
    @Before fun liveWallpaperSupported() {
        shadowOf(ApplicationProvider.getApplicationContext<android.content.Context>().packageManager).setSystemFeature(FEATURE_LIVE_WALLPAPER, true)
    }

    @Test fun launches_showsAppName() {
        compose.onNodeWithText("Paper Cliff").assertExists()
    }
}
