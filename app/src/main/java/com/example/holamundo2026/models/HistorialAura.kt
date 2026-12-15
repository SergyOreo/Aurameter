package com.example.holamundo2026.models

data class HistorialAura(
    val id: Int = 0,
    val tipo: String,          // "GANANCIA", "PÉRDIDA", "EMPATE"
    val cantidad: Int,          // Cantidad de Aura ganada/perdida
    val descripcion: String,   // Detalle del evento (ej: "Ruleta x2")
    val saldoResultante: Int,  // Saldo total tras la transacción
    val fecha: String          // Fecha/hora de la transacción
)
