package com.papercliff.app.ui.onboarding

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class OnboardingViewModelTest {
    private val res = ApplicationProvider.getApplicationContext<android.content.Context>().resources
    private val vm = OnboardingViewModel(res)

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

    // Si no se puede guardar `onboardingDone`, no se cierra la app ni se sigue: sale el aviso genérico.
    @Test fun finish_unexpectedError_toastsInsteadOfCrashing() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val failing = OnboardingViewModel(res) { throw IllegalStateException("fallo al guardar") }
            var went = false
            failing.finish { went = true }
            assertEquals("Algo salió mal. Vuelve a intentarlo.", failing.toasts.first())
            assertFalse(went)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
