package com.papercliff.app.core

import com.papercliff.app.domain.Order
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Test
import org.junit.Assert.assertEquals

class FormatsTest {
    @Test fun interval() { assertEquals(listOf("1 min","5 min","10 min","15 min","30 min","1 h","6 h","1 día"), listOf(1,5,10,15,30,60,360,1440).map(::intervalLabel)) }
    @Test fun intervalBig() { assertEquals("1" to "minuto", intervalBig(1)); assertEquals("10" to "minutos", intervalBig(10)); assertEquals("1" to "hora", intervalBig(60)); assertEquals("6" to "horas", intervalBig(360)); assertEquals("1" to "día", intervalBig(1440)) }
    @Test fun countdown() { assertEquals("07:42", countdownLabel(462.0)); assertEquals("07:42", countdownLabel(461.2)); assertEquals("00:00", countdownLabel(-3.0)); assertEquals("1:00:00", countdownLabel(3600.0)) }
    @Test fun numbers() { assertEquals("0,6", decimalEs(0.6)); assertEquals("2", decimalEs(2.0, 0)); assertEquals("0,6 %", percentEs(0.6)); assertEquals("1.204", thousandsEs(1204)); assertEquals("18", thousandsEs(18)) }
    @Test fun counts() { assertEquals("1 fondo", fondos(1)); assertEquals("12 fondos", fondos(12)) }
    @Test fun lines() {
        assertEquals("Cada 10 min · aleatorio", rhythmLine(10, Order.RANDOM))
        assertEquals("12 fondos · cada 10 min · aleatorio", carouselMeta(12, 10, Order.RANDOM))
        assertEquals("6 fondos · cada 1 h · en orden", carouselMeta(6, 60, Order.IN_ORDER))
        assertEquals("04 / 12", positionLabel(3, 12))
    }
    @Test fun dates() {
        val d = LocalDate.of(2026, 11, 26)
        assertEquals("jueves, 26 nov", lockDateShort(d)); assertEquals("jueves, 26 de noviembre", lockDateLong(d)); assertEquals("9:41", clockLabel(LocalTime.of(9, 41)))
    }
}
