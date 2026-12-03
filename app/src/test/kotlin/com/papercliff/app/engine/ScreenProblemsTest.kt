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

    // El permiso es de toda la app: va a las dos pestañas aunque solo se haya dibujado una (en HyperOS el bloqueo con un
    // álbum ni se carga). Se entra una vez; lo quita una carga sin fallo de permiso, pero no una pantalla vacía.
    @Test fun noPermission_bothScreens_entersOnce() {
        assertTrue(p.noPermission())
        assertFalse(p.noPermission())
        val both = mapOf(LOCK to NO_PERMISSION, HOME to NO_PERMISSION)
        assertEquals(both, p.snapshot())
        p.loaded(LOCK, hasCarousel = false, hasPhoto = false)   // nada asignado: no prueba que haya permiso
        assertEquals(both, p.snapshot())
        p.loaded(HOME, hasCarousel = true, hasPhoto = true)
        assertEquals(emptyMap<Screen, EngineProblem>(), p.snapshot())
        assertTrue(p.noPermission())   // se volvió a perder: otro aviso
    }
}
