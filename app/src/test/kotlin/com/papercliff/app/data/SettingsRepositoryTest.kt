package com.papercliff.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    private fun repoIn(scope: CoroutineScope): SettingsRepository {
        val file = File.createTempFile("settings", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        return SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
    }

    @Test fun defaults_matchSpec() = runTest {
        val repo = repoIn(backgroundScope)
        assertEquals(Settings(), repo.settings.first())
    }

    @Test fun update_persistsChanges() = runTest {
        val repo = repoIn(backgroundScope)
        repo.update { it.copy(themeMode = ThemeMode.DARK, lowBatteryThreshold = 30, lockScreenMode = LockScreenMode.STATIC) }
        assertEquals(
            Settings(themeMode = ThemeMode.DARK, lowBatteryThreshold = 30, lockScreenMode = LockScreenMode.STATIC),
            repo.settings.first(),
        )
    }
}
