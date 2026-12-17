package com.example.holamundo2026

import android.content.Intent
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import coil.Coil
import coil.request.ImageRequest
import com.google.android.material.button.MaterialButton

fun aplicarInsets(vista: View) {
    // Declaración
    val izquierda: Int
    val arriba: Int
    val derecha: Int
    val abajo: Int

    // Inicialización
    izquierda = vista.paddingLeft
    arriba = vista.paddingTop
    derecha = vista.paddingRight
    abajo = vista.paddingBottom

    // Ejecución
    ViewCompat.getWindowInsetsController(vista)?.isAppearanceLightStatusBars = true
    ViewCompat.setOnApplyWindowInsetsListener(vista, object : OnApplyWindowInsetsListener {
        override fun onApplyWindowInsets(view: View, insets: WindowInsetsCompat): WindowInsetsCompat {
            // Declaración
            val barras: androidx.core.graphics.Insets

            // Inicialización
            barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

            // Ejecución
            view.setPadding(izquierda + barras.left, arriba + barras.top, derecha + barras.right, abajo + barras.bottom)
            return insets
        }
    })
    ViewCompat.requestApplyInsets(vista)
}

fun cargarLogo(imagen: ImageView) {
    // Declaración
    val solicitud: ImageRequest

    // Inicialización
    solicitud = ImageRequest.Builder(imagen.context)
        .data(imagen.context.getString(R.string.logo_github_url))
        .placeholder(R.drawable.logo_aurameter)
        .error(R.drawable.logo_aurameter)
        .target(imagen)
        .build()

    // Ejecución
    Coil.imageLoader(imagen.context).enqueue(solicitud)
}

fun AppCompatActivity.configurarMenuInferior(actual: Class<out AppCompatActivity>) {
    // Declaración
    val btnRuleta: MaterialButton?
    val btnMovimiento: MaterialButton?
    val btnRanking: MaterialButton?
    val btnChat: MaterialButton?
    val bordeActivo: Int
    val escucha: View.OnClickListener

    // Inicialización
    btnRuleta = findViewById(R.id.btnMenuRuleta)
    btnMovimiento = findViewById(R.id.btnMenuMovimiento)
    btnRanking = findViewById(R.id.btnMenuRanking)
    btnChat = findViewById(R.id.btnMenuMensajes)
    bordeActivo = (2.5f * resources.displayMetrics.density).toInt()
    escucha = object : View.OnClickListener {
        override fun onClick(view: View) {
            // Declaración
            val destino: Class<out AppCompatActivity>?

            // Inicialización
            destino = when (view.id) {
                R.id.btnMenuRuleta -> RuletaActivity::class.java
                R.id.btnMenuMovimiento -> MovimientoActivity::class.java
                R.id.btnMenuRanking -> TopEspanaActivity::class.java
                R.id.btnMenuMensajes -> SocialActivity::class.java
                else -> null
            }

            // Ejecución
            if (destino != null && destino != actual) {
                val intent = Intent(this@configurarMenuInferior, destino)
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
                if (actual != MenuActivity::class.java) {
                    finish()
                }
            }
        }
    }

    // Ejecución
    if (actual == RuletaActivity::class.java) {
        btnRuleta?.strokeWidth = bordeActivo
    } else if (actual == MovimientoActivity::class.java) {
        btnMovimiento?.strokeWidth = bordeActivo
    } else if (actual == TopEspanaActivity::class.java) {
        btnRanking?.strokeWidth = bordeActivo
    } else if (actual == SocialActivity::class.java || actual == ChatActivity::class.java) {
        btnChat?.strokeWidth = bordeActivo
    }

    btnRuleta?.setOnClickListener(escucha)
    btnMovimiento?.setOnClickListener(escucha)
    btnRanking?.setOnClickListener(escucha)
    btnChat?.setOnClickListener(escucha)
}
