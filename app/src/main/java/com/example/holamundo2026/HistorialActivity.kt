package com.example.holamundo2026

import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.models.HistorialAura
import com.example.holamundo2026.ui.historial.HistorialAdapter
import com.google.firebase.auth.FirebaseAuth

class HistorialActivity : AppCompatActivity(), View.OnClickListener {
    private lateinit var dbHelper: DBHelper
    private lateinit var adapter: HistorialAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var txtEmptyState: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_historial)
        aplicarInsets(findViewById<View>(android.R.id.content))
        dbHelper = DBHelper(this, FirebaseAuth.getInstance().currentUser?.uid)
        recyclerView = findViewById(R.id.recyclerViewHistorial)
        txtEmptyState = findViewById(R.id.txtEmptyState)
        adapter = HistorialAdapter(emptyList())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        findViewById<View>(R.id.btnVolverHistorial).setOnClickListener(this)
        findViewById<View>(R.id.btnLimpiarHistorial).setOnClickListener(this)
        configurarMenuInferior(HistorialActivity::class.java)
        RetosDiarios.confirmarAccion(this, FirebaseAuth.getInstance().currentUser?.uid, RetosDiarios.EVENTO_HISTORIAL)
        cargarDatos()
    }

    override fun onClick(view: View) {
        if (view.id == R.id.btnVolverHistorial) {
            finish()
        } else {
            confirmarBorrado()
        }
    }

    private fun cargarDatos() {
        // Declaración
        val historial: List<HistorialAura>

        // Inicialización
        historial = dbHelper.obtenerHistorial()

        // Ejecución
        recyclerView.visibility = if (historial.isEmpty()) View.GONE else View.VISIBLE
        txtEmptyState.visibility = if (historial.isEmpty()) View.VISIBLE else View.GONE
        adapter.actualizarLista(historial)
    }

    private fun confirmarBorrado() {
        AlertDialog.Builder(this)
            .setTitle("Borrar historial")
            .setMessage("¿Quieres borrar los registros guardados en este dispositivo?")
            .setPositiveButton("Borrar", object : DialogInterface.OnClickListener {
                override fun onClick(dialog: DialogInterface, which: Int) {
                    dbHelper.limpiarHistorial()
                    cargarDatos()
                }
            })
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
