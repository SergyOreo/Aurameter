package com.example.holamundo2026

import org.junit.Assert.assertEquals
import org.junit.Test

class Movimiento67Test {

    @Test
    fun antesDeUnMinutoNoDaAura() {
        assertEquals(0, MovimientoActivity.calcularAura67(0))
        assertEquals(0, MovimientoActivity.calcularAura67(59))
    }

    @Test
    fun unMinutoDaMilDeAuraYCreceExponencialmente() {
        assertEquals(1000, MovimientoActivity.calcularAura67(60))
        assertEquals(2000, MovimientoActivity.calcularAura67(120))
        assertEquals(4000, MovimientoActivity.calcularAura67(180))
    }
}
