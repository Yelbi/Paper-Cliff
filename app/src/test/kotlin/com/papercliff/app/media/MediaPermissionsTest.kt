package com.papercliff.app.media

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaPermissionsTest {
    @Test fun q() { assertArrayEquals(arrayOf(READ_EXTERNAL_STORAGE), MediaPermissions.required(29)) }
    @Test fun t() { assertArrayEquals(arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO), MediaPermissions.required(33)) }
    @Test fun u() {
        assertArrayEquals(
            arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED),
            MediaPermissions.required(34),
        )
    }
}
