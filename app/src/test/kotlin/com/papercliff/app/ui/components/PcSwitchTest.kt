package com.papercliff.app.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PcSwitchTest {
    @get:Rule val c = createComposeRule()

    @Test fun toggles() {
        var on by mutableStateOf(false)
        c.setContent { PcSwitch(on, { on = !on }, Modifier.testTag("s")) }
        c.onNodeWithTag("s").assertIsOff().performClick()
        assertTrue(on)
    }
}
