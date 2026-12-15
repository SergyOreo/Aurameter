package com.example.holamundo2026.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.holamundo2026.models.HistorialAura
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DBHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "aurameter.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_HISTORIAL = "historial_aura"
        const val COLUMN_ID = "id"
        const val COLUMN_TIPO = "tipo"
        const val COLUMN_CANTIDAD = "cantidad"
        const val COLUMN_DESCRIPCION = "descripcion"
        const val COLUMN_SALDO_RESULTANTE = "saldo_resultante"
        const val COLUMN_FECHA = "fecha"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = ("CREATE TABLE " + TABLE_HISTORIAL + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TIPO + " TEXT, "
                + COLUMN_CANTIDAD + " INTEGER, "
                + COLUMN_DESCRIPCION + " TEXT, "
                + COLUMN_SALDO_RESULTANTE + " INTEGER, "
                + COLUMN_FECHA + " TEXT)")
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_HISTORIAL")
        onCreate(db)
    }

    fun registrarTransaccion(tipo: String, cantidad: Int, descripcion: String, saldoResultante: Int): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_TIPO, tipo)
            put(COLUMN_CANTIDAD, cantidad)
            put(COLUMN_DESCRIPCION, descripcion)
            put(COLUMN_SALDO_RESULTANTE, saldoResultante)
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
            put(COLUMN_FECHA, sdf.format(Date()))
        }
        val id = db.insert(TABLE_HISTORIAL, null, values)
        db.close()
        return id
    }

    fun obtenerHistorial(): List<HistorialAura> {
        val lista = mutableListOf<HistorialAura>()
        val selectQuery = "SELECT * FROM $TABLE_HISTORIAL ORDER BY $COLUMN_ID DESC"
        val db = readableDatabase
        val cursor = db.rawQuery(selectQuery, null)

        if (cursor.moveToFirst()) {
            do {
                val item = HistorialAura(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    tipo = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TIPO)),
                    cantidad = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CANTIDAD)),
                    descripcion = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPCION)),
                    saldoResultante = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SALDO_RESULTANTE)),
                    fecha = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FECHA))
                )
                lista.add(item)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return lista
    }

    fun obtenerUltimoSaldo(): Int? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT $COLUMN_SALDO_RESULTANTE FROM $TABLE_HISTORIAL ORDER BY $COLUMN_ID DESC LIMIT 1", null)
        var saldo: Int? = null
        if (cursor.moveToFirst()) {
            saldo = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return saldo
    }

    fun limpiarHistorial() {
        val db = writableDatabase
        db.delete(TABLE_HISTORIAL, null, null)
        db.close()
    }
}
