package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Duration
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MenuActivity : AppCompatActivity(), View.OnClickListener, android.content.SharedPreferences.OnSharedPreferenceChangeListener {
    private val auth = FirebaseAuth.getInstance()
    private val firebase = FBHelper()
    private val zona = ZoneId.of("Europe/Madrid")
    private val reloj = Handler(Looper.getMainLooper())
    private val cambioDeDia = object : Runnable {
        override fun run() {
            mostrarRetos()
        }
    }

    private lateinit var contenedor: LinearLayout
    private lateinit var fecha: TextView
    private lateinit var progreso: TextView
    private lateinit var barraProgreso: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.menu)
        aplicarInsets(findViewById(R.id.raizMenu))
        cargarLogo(findViewById(R.id.imgUsuario))
        contenedor = findViewById(R.id.listaRetos)
        progreso = findViewById(R.id.progresoRetos)
        barraProgreso = findViewById(R.id.progressRetosDiarios)
        fecha = findViewById(R.id.txtSubtituloMenu)
        findViewById<View>(R.id.btnMenuVolver).setOnClickListener(this)
        findViewById<View>(R.id.txtAuraBalanceMenu).setOnClickListener(this)
        findViewById<View>(R.id.imgUsuario).setOnClickListener(this)
        findViewById<View>(R.id.imgUsuario).contentDescription = "Perfil"
        configurarMenuInferior(MenuActivity::class.java)
    }

    override fun onResume() {
        super.onResume()
        getSharedPreferences("retos_app_" + (auth.currentUser?.uid ?: "invitado"), MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(this)
        mostrarRetos()
        cargarPerfil()
        RetosDiarios.cargar(applicationContext, auth.currentUser?.uid, object : Runnable {
            override fun run() {
                if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                    mostrarRetos()
                    cargarPerfil()
                }
            }
        })
    }

    override fun onPause() {
        reloj.removeCallbacks(cambioDeDia)
        getSharedPreferences("retos_app_" + (auth.currentUser?.uid ?: "invitado"), MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(this)
        super.onPause()
    }

    override fun onSharedPreferenceChanged(prefs: android.content.SharedPreferences, clave: String?) {
        mostrarRetos()
        cargarPerfil()
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnMenuVolver -> finish()
            R.id.txtAuraBalanceMenu -> startActivity(Intent(this, HistorialActivity::class.java))
            R.id.imgUsuario -> mostrarCuenta()
        }
    }

    private fun cargarPerfil() {
        // Declaración
        val uid: String?
        val perfil: TextView
        val contador: TextView

        // Inicialización
        uid = auth.currentUser?.uid
        perfil = findViewById(R.id.txtNivel)
        contador = findViewById(R.id.txtAuraBalanceMenu)

        // Ejecución
        if (uid == null) {
            perfil.text = "Invitado"
            contador.text = "✨ ${DBHelper(this).obtenerUltimoSaldo() ?: RuletaActivity.SALDO_INICIAL}"
        } else {
            perfil.text = "Cargando…"
            contador.text = "✨ —"
            firebase.obtenerPerfil(uid).addOnCompleteListener(this, object : OnCompleteListener<DocumentSnapshot> {
                override fun onComplete(task: Task<DocumentSnapshot>) {
                    if (task.isSuccessful) {
                        perfil.text = task.result.getString("usuario") ?: "Jugador"
                        contador.text = "✨ ${task.result.getLong("aura") ?: 0}"
                    } else {
                        perfil.text = "Jugador"
                    }
                }
            })
        }
    }

    private fun mostrarRetos() {
        // Declaración
        val ahora: ZonedDateTime
        val dia: java.time.LocalDate
        val siguienteDia: ZonedDateTime
        val formato: DateTimeFormatter
        val retosHoy: List<RetosDiarios.DefinicionReto>
        val uid: String?
        var completados: Int

        // Inicialización
        ahora = ZonedDateTime.now(zona)
        dia = ahora.toLocalDate()
        siguienteDia = dia.plusDays(1).atStartOfDay(zona)
        formato = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-ES"))
        retosHoy = RetosDiarios.obtenerRetosDeHoy(dia)
        uid = auth.currentUser?.uid
        completados = 0

        // Ejecución
        fecha.text = dia.format(formato)
        contenedor.removeAllViews()
        for (reto in retosHoy) {
            val hecho: Boolean = RetosDiarios.estaCompletadoHoy(this, uid, reto.id)
            if (hecho) {
                completados++
            }
            agregarReto(reto, hecho)
        }
        progreso.text = "$completados/${retosHoy.size} hechos"
        barraProgreso.progress = completados
        reloj.removeCallbacks(cambioDeDia)
        reloj.postDelayed(cambioDeDia, Duration.between(ahora, siguienteDia).toMillis().coerceAtLeast(1L))
    }

    private fun agregarReto(reto: RetosDiarios.DefinicionReto, hecho: Boolean) {
        // Declaración
        val vista: View
        val card: MaterialCardView
        val icono: TextView
        val titulo: TextView
        val estado: TextView
        val recompensa: TextView

        // Inicialización
        vista = LayoutInflater.from(this).inflate(R.layout.item_reto, contenedor, false)
        card = vista.findViewById(R.id.cardItemReto)
        icono = vista.findViewById(R.id.txtIconoReto)
        titulo = vista.findViewById(R.id.txtTituloReto)
        estado = vista.findViewById(R.id.txtEstadoReto)
        recompensa = vista.findViewById(R.id.txtRecompensaReto)

        // Ejecución
        titulo.text = reto.titulo
        recompensa.text = "+${reto.recompensa} ✨"
        if (hecho) {
            icono.text = "✅"
            estado.text = "Completado hoy"
            estado.setTextColor(ContextCompat.getColor(this, R.color.aura_teal))
            card.setCardBackgroundColor(android.graphics.Color.parseColor("#ECFDF5"))
            card.strokeColor = android.graphics.Color.parseColor("#99F6E4")
        } else {
            icono.text = "⏳"
            estado.text = "Toca para ir · Se confirma al hacerlo"
            card.setOnClickListener(object : View.OnClickListener {
                override fun onClick(v: View) {
                    abrirDestinoReto(reto.id)
                }
            })
        }
        contenedor.addView(vista)
    }

    private fun abrirDestinoReto(retoId: String) {
        // Declaración
        val destino: Class<out AppCompatActivity>?

        // Inicialización
        destino = when (retoId) {
            RetosDiarios.EVENTO_RULETA, RetosDiarios.EVENTO_APUESTA_100 -> RuletaActivity::class.java
            RetosDiarios.EVENTO_MOVIMIENTO_67 -> MovimientoActivity::class.java
            RetosDiarios.EVENTO_TOP_ESPANA -> TopEspanaActivity::class.java
            RetosDiarios.EVENTO_SOCIAL -> SocialActivity::class.java
            RetosDiarios.EVENTO_CHAT -> ChatActivity::class.java
            RetosDiarios.EVENTO_HISTORIAL -> HistorialActivity::class.java
            else -> null
        }

        // Ejecución
        if (destino != null) {
            startActivity(Intent(this, destino))
        }
    }

    private fun mostrarCuenta() {
        if (auth.currentUser == null) {
            abrirLogin()
        } else {
            AlertDialog.Builder(this).setTitle("Tu cuenta")
                .setMessage("Puedes cambiar de jugador desde la pantalla de inicio de sesión.")
                .setPositiveButton("Cerrar sesión", object : android.content.DialogInterface.OnClickListener {
                    override fun onClick(dialog: android.content.DialogInterface, which: Int) {
                        auth.signOut()
                        abrirLogin()
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun abrirLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
