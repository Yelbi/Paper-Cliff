package com.papercliff.app.engine

import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Screen.HOME
import com.papercliff.app.domain.Screen.LOCK
import com.papercliff.app.engine.EngineProblem.NO_ITEMS
import com.papercliff.app.engine.EngineProblem.NO_PERMISSION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenProblemsTest {
    private val p = ScreenProblems()

    // Una pantalla sin carrusel ni foto no tiene fotos que perder: su fondo liso no es NO_ITEMS (Ruling 4).
    @Test fun noCarousel_noItemsNotPublished() {
        assertFalse(p.loaded(HOME, hasCarousel = false, hasPhoto = false))
        assertEquals(emptyMap<Screen, EngineProblem>(), p.snapshot())
    }

    // Cada pantalla con su problema; se entra en él (y se avisa) una sola vez.
    @Test fun noItems_perScreen_entersOnce() {
        assertTrue(p.loaded(LOCK, hasCarousel = true, hasPhoto = false))
        assertFalse(p.loaded(LOCK, hasCarousel = true, hasPhoto = false))
        assertFalse(p.loaded(HOME, hasCarousel = true, hasPhoto = true))
        assertEquals(mapOf(LOCK to NO_ITEMS), p.snapshot())
        p.loaded(LOCK, hasCarousel = true, hasPhoto = true)
        assertEquals(emptyMap<Screen, EngineProblem>(), p.snapshot())
    }

    // Sin permiso se entra si ninguna pantalla lo tenía: un fallo más no vuelve a avisar.
    @Test fun noPermission_entersOnlyFromNone() {
        assertTrue(p.noPermission(listOf(LOCK, HOME)))
        assertFalse(p.noPermission(listOf(HOME)))
        p.loaded(HOME, hasCarousel = true, hasPhoto = true)
        assertFalse(p.noPermission(listOf(LOCK)))   // el bloqueo seguía sin permiso
        p.loaded(LOCK, hasCarousel = true, hasPhoto = true)
        assertTrue(p.noPermission(listOf(LOCK)))
        assertEquals(mapOf(LOCK to NO_PERMISSION), p.snapshot())
        assertFalse(ScreenProblems().noPermission(emptyList()))
    }
}
