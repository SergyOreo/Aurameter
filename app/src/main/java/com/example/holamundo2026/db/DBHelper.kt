package com.example.holamundo2026.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.holamundo2026.models.HistorialAura
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DBHelper(context: Context, uid: String? = null) : SQLiteOpenHelper(
    context, if (uid == null) "aurameter.db" else "aurameter_${uid}.db", null, 1
) {
    companion object {
        private const val TABLA = "historial_aura"
        private val columnas = arrayOf("id", "tipo", "cantidad", "descripcion", "saldo_resultante", "fecha")
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLA (id INTEGER PRIMARY KEY AUTOINCREMENT, tipo TEXT, " +
                "cantidad INTEGER, descripcion TEXT, saldo_resultante INTEGER, fecha TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun registrarTransaccion(tipo: String, cantidad: Int, descripcion: String, saldoResultante: Int): Long {
        // Declaración
        val datos: ContentValues
        val formato: SimpleDateFormat
        val id: Long

        // Inicialización
        datos = ContentValues()
        formato = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

        // Ejecución
        datos.put("tipo", tipo)
        datos.put("cantidad", cantidad)
        datos.put("descripcion", descripcion)
        datos.put("saldo_resultante", saldoResultante)
        datos.put("fecha", formato.format(Date()))
        try {
            id = writableDatabase.insert(TABLA, null, datos)
        } finally {
            close()
        }
        return id
    }

    fun obtenerHistorial(): List<HistorialAura> {
        // Declaración
        val historial: MutableList<HistorialAura>
        var cursor: Cursor?

        // Inicialización
        historial = mutableListOf()
        cursor = null

        // Ejecución
        try {
            cursor = readableDatabase.query(TABLA, columnas, null, null, null, null, "id DESC")
            while (cursor.moveToNext()) {
                historial.add(HistorialAura(
                    id = cursor.getInt(0),
                    tipo = cursor.getString(1),
                    cantidad = cursor.getInt(2),
                    descripcion = cursor.getString(3),
                    saldoResultante = cursor.getInt(4),
                    fecha = cursor.getString(5)
                ))
            }
        } finally {
            cursor?.close()
            close()
        }
        return historial
    }

    fun obtenerUltimoSaldo(): Int? {
        // Declaración
        var cursor: Cursor?
        var saldo: Int?

        // Inicialización
        cursor = null
        saldo = null

        // Ejecución
        try {
            cursor = readableDatabase.query(TABLA, arrayOf("saldo_resultante"), null, null, null, null, "id DESC", "1")
            if (cursor.moveToFirst()) {
                saldo = cursor.getInt(0)
            }
        } finally {
            cursor?.close()
            close()
        }
        return saldo
    }

    fun limpiarHistorial() {
        try {
            writableDatabase.delete(TABLA, null, null)
        } finally {
            close()
        }
    }
}
