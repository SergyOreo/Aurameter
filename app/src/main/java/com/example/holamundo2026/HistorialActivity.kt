package com.example.holamundo2026

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.models.HistorialAura
import com.example.holamundo2026.ui.historial.HistorialAdapter

class HistorialActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var adapter: HistorialAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var txtEmptyState: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_historial)

        findViewById<View>(android.R.id.content)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        dbHelper = DBHelper(this)

        val btnVolver = findViewById<Button>(R.id.btnVolverHistorial)
        val btnLimpiar = findViewById<Button>(R.id.btnLimpiarHistorial)
        recyclerView = findViewById(R.id.recyclerViewHistorial)
        txtEmptyState = findViewById(R.id.txtEmptyState)

        adapter = HistorialAdapter(emptyList())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        btnVolver.setOnClickListener {
            finish()
        }

        btnLimpiar.setOnClickListener {
            confirmarBorrado()
        }

        cargarDatos()
    }

    private fun cargarDatos() {
        val historial = dbHelper.obtenerHistorial()
        mostrarLista(historial)
    }

    private fun mostrarLista(historial: List<HistorialAura>) {
        if (historial.isEmpty()) {
            recyclerView.visibility = View.GONE
            txtEmptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            txtEmptyState.visibility = View.GONE
            adapter.actualizarLista(historial)
        }
    }

    private fun confirmarBorrado() {
        AlertDialog.Builder(this)
            .setTitle("🗑️ Borrar Historial")
            .setMessage("¿Estás seguro de que deseas borrar todos los registros del historial local en SQLite?")
            .setPositiveButton("Sí, borrar") { _, _ ->
                dbHelper.limpiarHistorial()
                cargarDatos()
                Toast.makeText(this, "Historial eliminado correctamente", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
