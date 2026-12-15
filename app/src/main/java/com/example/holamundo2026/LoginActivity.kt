package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        // Manejo de insets para bordes de pantalla
        findViewById<android.view.View>(android.R.id.content)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        val etUsuario = findViewById<EditText>(R.id.etUsuario)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnRegistro = findViewById<Button>(R.id.btnRegistro)
        val txtOlvidada = findViewById<TextView>(R.id.txtOlvidada)
        val txtInvitado = findViewById<TextView>(R.id.txtInvitado)

        // Iniciar sesión y entrar al Menú Principal
        btnLogin.setOnClickListener {
            val user = etUsuario.text.toString().trim()
            val nombre = if (user.isNotEmpty()) user else "Aventurero"
            Toast.makeText(this, "¡Bienvenido de nuevo, $nombre! 🚀", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Crear Cuenta
        btnRegistro.setOnClickListener {
            Toast.makeText(this, "🎉 ¡Cuenta creada con éxito! Entrando...", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Recuperar contraseña
        txtOlvidada.setOnClickListener {
            Toast.makeText(this, "📩 Te hemos enviado un correo de recuperación", Toast.LENGTH_SHORT).show()
        }

        // Entrar como invitado
        txtInvitado.setOnClickListener {
            Toast.makeText(this, "🎮 Entrando en Modo Invitado", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
