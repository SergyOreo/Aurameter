package com.example.holamundo2026

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RetosDiariosTest {

    @Test
    fun devuelveTresRetosDistintosDeLaAppCadaDia() {
        val retos = RetosDiarios.obtenerRetosDeHoy(LocalDate.of(2026, 12, 17))
        assertEquals(3, retos.size)
        val ids = HashSet<String>()
        for (reto in retos) {
            ids.add(reto.id)
            assertTrue(reto.recompensa > 0)
        }
        assertEquals(3, ids.size)
    }
}
