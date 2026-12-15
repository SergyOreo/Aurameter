package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import coil.load

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnJugar = findViewById<Button>(R.id.btnJugar)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val cardInfo = findViewById<CardView>(R.id.cardInfo)
        val urlFoto = "https://raw.githubusercontent.com/usuario/repo/main/imagenes/foto.jpg"

        // Botón ¡JUGAR! lleva al Menú de juego
        btnJugar.setOnClickListener {
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
        }

        // Botón Iniciar Sesión lleva a LoginActivity
        btnLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        // Tocar la tarjeta de retos también lleva al Menú
        cardInfo.setOnClickListener {
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
        }

    }

    private fun loadFromUrl() {
        val imageUrl = "https://raw.githubusercontent.com/crufigar/crufigar/main/recursos/gatito.jpg"
        imageFromUrl.load(imageUrl)
    }
}