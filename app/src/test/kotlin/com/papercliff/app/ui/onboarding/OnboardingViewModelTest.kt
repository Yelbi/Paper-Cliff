package com.papercliff.app.ui.onboarding

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingViewModelTest {
    private val vm = OnboardingViewModel(ApplicationProvider.getApplicationContext<android.content.Context>().resources)

    @Test fun bothMissing() { vm.refresh(false, false, false); assertEquals("Faltan 2 obligatorios", vm.perms.value.footer); assertFalse(vm.perms.value.canContinue) }
    @Test fun oneMissing() { vm.refresh(true, false, false); assertEquals("Falta 1 obligatorio", vm.perms.value.footer) }
    @Test fun allRequired() { vm.refresh(true, true, false); assertEquals("Todo listo", vm.perms.value.footer); assertTrue(vm.perms.value.canContinue) }
    @Test fun wallpaperRow_textsFromSpec() {
        vm.refresh(false, false, false)
        val r = vm.perms.value.required[1]
        assertEquals("Fondo animado", r.title)
        assertEquals("Para cambiar el fondo a tiempo, aunque la app esté cerrada.", r.why)
        assertEquals("Activar", r.button)
    }
}
