package com.papercliff.app.testing

import com.papercliff.app.core.Clock

/** Reloj de pruebas: `now()` devuelve [t], que la prueba cambia a mano (milisegundos). */
class FakeClock(var t: Long) : Clock {
    override fun now() = t
}
