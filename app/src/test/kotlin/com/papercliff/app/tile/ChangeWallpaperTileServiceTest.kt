package com.papercliff.app.tile

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.papercliff.app.PaperCliffApp
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.engine.EngineListener
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

@RunWith(AndroidJUnit4::class)
class ChangeWallpaperTileServiceTest {
    @Test fun click_skipsBoth() {
        val hub = ApplicationProvider.getApplicationContext<PaperCliffApp>().graph.engineHub
        var got: Set<com.papercliff.app.domain.Screen>? = null
        hub.attach(object : EngineListener { override fun onSkip(screens: Set<com.papercliff.app.domain.Screen>) { got = screens }; override fun onReload() {} })
        // Sin fondo activo (Robolectric), el clic abre la app en vez de cambiar: se simula con el fondo activo en la lógica pura.
        ChangeWallpaperTileService.onTileClick(active = true, skip = { hub.skip() }, openApp = { error("no debe abrir la app") })
        assertEquals(setOf(LOCK, HOME), got)
        Robolectric.setupService(ChangeWallpaperTileService::class.java) // el servicio se crea sin fallar
    }

    @Test fun click_inactive_opensApp() {
        var opened = false
        ChangeWallpaperTileService.onTileClick(active = false, skip = { error("no debe cambiar") }, openApp = { opened = true })
        assertEquals(true, opened)
    }
}
