package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), View.OnClickListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        aplicarInsets(findViewById<View>(android.R.id.content))
        cargarLogo(findViewById(R.id.imgLogo))
        findViewById<View>(R.id.btnJugar).setOnClickListener(this)
        findViewById<View>(R.id.btnLogin).setOnClickListener(this)
        findViewById<View>(R.id.cardInfo).setOnClickListener(this)
    }

    override fun onClick(view: View) {
        // Declaración
        val destino: Class<*>

        // Inicialización
        destino = if (view.id == R.id.btnLogin) LoginActivity::class.java else MenuActivity::class.java

        // Ejecución
        startActivity(Intent(this, destino))
    }
}
