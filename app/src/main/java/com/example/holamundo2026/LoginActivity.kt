package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.holamundo2026.db.UsuarioFBHelper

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

        val usuarios = UsuarioFBHelper()

        fun irAlMenu() {
            startActivity(Intent(this, MenuActivity::class.java))
            finish()
        }

        fun datosValidos(): Boolean {
            val email = etUsuario.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etUsuario.error = "Correo no válido"
                return false
            }
            if (etPassword.text.length < 6) {
                etPassword.error = "Mínimo 6 caracteres"
                return false
            }
            return true
        }

        fun alternarBotones(habilitado: Boolean) {
            btnLogin.isEnabled = habilitado
            btnRegistro.isEnabled = habilitado
        }

        // Si ya hay sesión iniciada, saltar el login
        if (usuarios.usuarioActual != null) {
            irAlMenu()
            return
        }

        btnLogin.setOnClickListener {
            if (!datosValidos()) return@setOnClickListener
            alternarBotones(false)
            usuarios.iniciarSesion(
                etUsuario.text.toString().trim(), etPassword.text.toString(),
                onSuccess = {
                    Toast.makeText(this, "¡Bienvenido de nuevo! 🚀", Toast.LENGTH_SHORT).show()
                    irAlMenu()
                },
                onFailure = {
                    alternarBotones(true)
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                }
            )
        }

        btnRegistro.setOnClickListener {
            if (!datosValidos()) return@setOnClickListener
            alternarBotones(false)
            usuarios.registrar(
                etUsuario.text.toString().trim(), etPassword.text.toString(),
                onSuccess = {
                    Toast.makeText(this, "🎉 ¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show()
                    irAlMenu()
                },
                onFailure = {
                    alternarBotones(true)
                    Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                }
            )
        }

        txtOlvidada.setOnClickListener {
            val email = etUsuario.text.toString().trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etUsuario.error = "Escribe tu correo primero"
                return@setOnClickListener
            }
            usuarios.recuperarPassword(
                email,
                onSuccess = { Toast.makeText(this, "📩 Correo de recuperación enviado", Toast.LENGTH_SHORT).show() },
                onFailure = { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
            )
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
