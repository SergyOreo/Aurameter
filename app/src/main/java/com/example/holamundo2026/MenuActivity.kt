package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView

class MenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.menu)

        findViewById<android.view.View>(android.R.id.content)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        // Elementos de la interfaz
        val txtNivel = findViewById<TextView>(R.id.txtNivel)
        val imgUsuario = findViewById<ImageView>(R.id.imgUsuario)
        val cardRetos = findViewById<MaterialCardView>(R.id.cardRetos)

        // Botones del menú inferior
        val btnMenuVolver = findViewById<Button>(R.id.btnMenuVolver)
        val btnMenuRuleta = findViewById<Button>(R.id.btnMenuRuleta)
        val btnMenuMapa = findViewById<Button>(R.id.btnMenuMapa)
        val btnMenuMensajes = findViewById<Button>(R.id.btnMenuMensajes)
        val btnMenuComunidad = findViewById<Button>(R.id.btnMenuComunidad)
        val btnMenuRanking = findViewById<Button>(R.id.btnMenuRanking)

        // Navegación
        btnMenuVolver.setOnClickListener {
            finish()
        }

        btnMenuRuleta.setOnClickListener {
            val intent = Intent(this, RuletaActivity::class.java)
            startActivity(intent)
        }

        btnMenuMapa.setOnClickListener {
            val intent = Intent(this, MapaActivity::class.java)
            startActivity(intent)
        }

        btnMenuMensajes.setOnClickListener {
            Toast.makeText(this, "💬 ¡Bandeja de chat en preparación! 🚀", Toast.LENGTH_SHORT).show()
        }

        btnMenuComunidad.setOnClickListener {
            Toast.makeText(this, "👥 Conoce a otros guardianes del Aura pronto ✨", Toast.LENGTH_SHORT).show()
        }

        btnMenuRanking.setOnClickListener {
            Toast.makeText(this, "🏆 ¡Estás en el puesto #4 del ranking global!", Toast.LENGTH_SHORT).show()
        }

        cardRetos.setOnClickListener {
            Toast.makeText(this, "🎯 ¡Completa tus retos para ganar 380 Aura hoy!", Toast.LENGTH_SHORT).show()
        }

        imgUsuario.setOnClickListener {
            Toast.makeText(this, "👤 Perfil de Aventurero • Nivel 10", Toast.LENGTH_SHORT).show()
        }

        txtNivel.setOnClickListener {
            Toast.makeText(this, "⭐ Sube al Nivel 11 completando más misiones", Toast.LENGTH_SHORT).show()
        }
    }
}
