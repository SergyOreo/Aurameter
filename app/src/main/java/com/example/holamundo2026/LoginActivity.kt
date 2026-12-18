package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.example.holamundo2026.db.FBHelper
import java.util.Locale

class LoginActivity : AppCompatActivity(), View.OnClickListener {
    private lateinit var campoUsuario: EditText
    private lateinit var campoClave: EditText
    private lateinit var boton: Button
    private val auth = FirebaseAuth.getInstance()
    private var ingresando = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Declaración
        val invitado: TextView

        // Inicialización
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        aplicarInsets(findViewById<View>(android.R.id.content))
        cargarLogo(findViewById(R.id.imgMascota))
        campoUsuario = findViewById(R.id.etUsuario)
        campoClave = findViewById(R.id.etPassword)
        boton = findViewById(R.id.btnLogin)
        invitado = findViewById(R.id.txtInvitado)

        // Ejecución
        boton.setOnClickListener(this)
        invitado.setOnClickListener(this)
    }

    override fun onClick(view: View) {
        if (!ingresando) {
            if (view.id == R.id.txtInvitado) {
                auth.signOut()
                abrirMenu()
            } else {
                iniciarSesion()
            }
        }
    }

    private fun iniciarSesion() {
        // Declaración
        val usuario: String
        val clave: String

        // Inicialización
        usuario = campoUsuario.text.toString().trim().lowercase(Locale.ROOT)
        clave = campoClave.text.toString()

        // Ejecución
        if (usuario !in setOf("amelero", "sergio", "muriel", "ivan") ||
            !clave.matches(Regex("[0-9]{4}"))
        ) {
            mostrarError("Revisa el usuario y el PIN de cuatro dígitos.")
        } else {
            ingresando = true
            boton.isEnabled = false
            auth.signOut()
            auth.signInWithEmailAndPassword("$usuario@aurameter.invalid", "$usuario-$clave")
                .addOnCompleteListener(this, object : OnCompleteListener<AuthResult> {
                    override fun onComplete(task: Task<AuthResult>) {
                        // Declaración
                        val uid: String?

                        // Inicialización
                        uid = if (task.isSuccessful) task.result.user?.uid else null

                        // Ejecución
                        if (uid == null) {
                            mostrarError("No se pudo iniciar sesión. Revisa tus datos y tu conexión.")
                        } else {
                            validarPerfil(uid)
                        }
                    }
                })
        }
    }

    private fun validarPerfil(uid: String) {
        FBHelper().obtenerPerfil(uid)
            .addOnCompleteListener(this, object : OnCompleteListener<DocumentSnapshot> {
                override fun onComplete(task: Task<DocumentSnapshot>) {
                    if (task.isSuccessful && task.result.exists()) {
                        abrirMenu()
                    } else {
                        auth.signOut()
                        mostrarError("No se pudo cargar un perfil autorizado.")
                    }
                }
            })
    }

    override fun onResume() {
        super.onResume()
        ingresando = false
        boton.isEnabled = true
    }

    private fun mostrarError(mensaje: String) {
        ingresando = false
        boton.isEnabled = true
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }

    private fun abrirMenu() {
        startActivity(Intent(this, MenuActivity::class.java))
        finish()
    }
}
