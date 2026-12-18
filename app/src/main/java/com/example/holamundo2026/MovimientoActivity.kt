package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.pow
import kotlin.math.roundToInt

class MovimientoActivity :
    AppCompatActivity(),
    DetectorSacudida.Receptor,
    DetectorSacudida.ReceptorMovimiento,
    View.OnClickListener {

    private val auth = FirebaseAuth.getInstance()
    private val firebase = FBHelper()
    private val reloj = Handler(Looper.getMainLooper())

    private lateinit var detector: DetectorSacudida
    private lateinit var txtEstado67: TextView
    private lateinit var txtCronometro67: TextView
    private lateinit var progress67: ProgressBar
    private lateinit var txtPremio67: TextView
    private lateinit var txtMovimiento: TextView
    private lateinit var btnAccion67: MaterialButton

    private var abriendoRuleta = false
    private var sensorDisponible = true
    private var sesion67Activa = false
    private var moviendoActualmente = false
    private var guardandoPremio = false
    private var inicioRachaMs = 0L
    private var ultimoImpulsoMs = 0L
    private var segundosAcumulados = 0

    private val actualizador = object : Runnable {
        override fun run() {
            actualizarRacha()
            if (sesion67Activa) {
                reloj.postDelayed(this, 100L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movimiento)
        aplicarInsets(findViewById(R.id.raizMovimiento))

        detector = DetectorSacudida(this, this, this)
        txtEstado67 = findViewById(R.id.txtEstado67)
        txtCronometro67 = findViewById(R.id.txtCronometro67)
        progress67 = findViewById(R.id.progress67)
        txtPremio67 = findViewById(R.id.txtPremio67)
        txtMovimiento = findViewById(R.id.txtMovimiento)
        btnAccion67 = findViewById(R.id.btnAccion67)

        btnAccion67.setOnClickListener(this)
        findViewById<View>(R.id.btnGirarMovimiento).setOnClickListener(this)
        findViewById<View>(R.id.btnVolverMovimiento).setOnClickListener(this)
        configurarMenuInferior(MovimientoActivity::class.java)
        actualizarInterfaz67()
    }

    override fun onResume() {
        super.onResume()
        abriendoRuleta = false
        sensorDisponible = detector.iniciar()
        if (!sensorDisponible) {
            txtMovimiento.setText(R.string.movimiento_no_disponible)
            txtEstado67.text = "Acelerómetro no disponible"
        }
    }

    override fun onPause() {
        reloj.removeCallbacks(actualizador)
        if (sesion67Activa) {
            finalizarYCobrar67()
            sesion67Activa = false
        }
        detector.detener()
        super.onPause()
    }

    override fun onClick(view: View) {
        if (view.id == R.id.btnVolverMovimiento) {
            finish()
        } else if (view.id == R.id.btnGirarMovimiento) {
            abrirRuleta(false)
        } else if (view.id == R.id.btnAccion67) {
            pulsarAccion67()
        }
    }

    override fun alSacudir(): Boolean {
        // Declaración
        val resultado: Boolean

        // Ejecución
        if (sesion67Activa) {
            resultado = false
        } else {
            resultado = abrirRuleta(true)
        }
        return resultado
    }

    override fun alDetectarMovimiento(ahora: Long) {
        if (sesion67Activa && !guardandoPremio) {
            ultimoImpulsoMs = ahora
            if (!moviendoActualmente) {
                moviendoActualmente = true
                inicioRachaMs = ahora
                segundosAcumulados = 0
                txtEstado67.text = "¡Sigue así! Moviendo 67…"
            }
        }
    }

    private fun pulsarAccion67() {
        if (!guardandoPremio) {
            if (!sesion67Activa) {
                if (!sensorDisponible) {
                    Toast.makeText(this, R.string.movimiento_no_disponible, Toast.LENGTH_SHORT).show()
                } else {
                    iniciarSesion67()
                }
            } else {
                finalizarYCobrar67()
            }
        }
    }

    private fun iniciarSesion67() {
        sesion67Activa = true
        moviendoActualmente = false
        inicioRachaMs = 0L
        ultimoImpulsoMs = 0L
        segundosAcumulados = 0
        txtEstado67.text = "Mueve el teléfono en 67 para empezar"
        btnAccion67.text = "Detener Movimiento 67"
        actualizarInterfaz67()
        reloj.removeCallbacks(actualizador)
        reloj.post(actualizador)
    }

    private fun actualizarRacha() {
        // Declaración
        val ahora: Long
        val premio: Int

        // Inicialización
        ahora = SystemClock.elapsedRealtime()

        // Ejecución
        if (sesion67Activa && moviendoActualmente) {
            if (ahora - ultimoImpulsoMs > TIEMPO_SIN_MOVIMIENTO_MS) {
                premio = calcularAura67(segundosAcumulados)
                if (premio > 0) {
                    finalizarYCobrar67()
                } else {
                    moviendoActualmente = false
                    inicioRachaMs = 0L
                    segundosAcumulados = 0
                    txtEstado67.text = "Se detuvo antes del minuto · Intenta otra vez"
                    btnAccion67.text = "Detener Movimiento 67"
                    actualizarInterfaz67()
                }
            } else {
                segundosAcumulados = ((ahora - inicioRachaMs) / 1000L).toInt()
                premio = calcularAura67(segundosAcumulados)
                if (premio > 0) {
                    txtEstado67.text = "🔥 ¡Meta superada! Sigue para multiplicar"
                    btnAccion67.text = "Cobrar +$premio Aura"
                } else {
                    txtEstado67.text = "⚡ Movimiento 67 en curso…"
                    btnAccion67.text = "Detener Movimiento 67"
                }
                actualizarInterfaz67()
            }
        }
    }

    private fun finalizarYCobrar67() {
        // Declaración
        val segundosFinales: Int
        val premio: Int
        val uid: String?

        // Inicialización
        segundosFinales = segundosAcumulados
        premio = calcularAura67(segundosFinales)
        uid = auth.currentUser?.uid
        sesion67Activa = false
        moviendoActualmente = false
        reloj.removeCallbacks(actualizador)

        // Ejecución
        if (premio <= 0) {
            segundosAcumulados = 0
            txtEstado67.text = "Necesitas 1 minuto seguido para ganar Aura"
            btnAccion67.text = "⚡ Iniciar Movimiento 67"
            actualizarInterfaz67()
        } else if (uid == null) {
            segundosAcumulados = 0
            RetosDiarios.confirmarAccion(this, null, RetosDiarios.EVENTO_MOVIMIENTO_67)
            txtEstado67.text = "¡Ganaste $premio Aura (modo invitado)!"
            btnAccion67.text = "⚡ Iniciar Movimiento 67"
            actualizarInterfaz67()
            Toast.makeText(
                this,
                "¡Completaste ${segundosFinales}s ($premio Aura)! Inicia sesión para guardarlo.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            PremiosPendientes.agregar(applicationContext, uid,
                "movimiento_" + java.util.UUID.randomUUID().toString(), premio,
                "Movimiento 67 (${segundosFinales}s)")
            RetosDiarios.confirmarAccion(this, uid, RetosDiarios.EVENTO_MOVIMIENTO_67)
            segundosAcumulados = 0
            txtEstado67.text = "Premio guardado. Se acreditará al conectar."
            btnAccion67.text = "Iniciar Movimiento 67"
            actualizarInterfaz67()
        }
    }

    private fun actualizarInterfaz67() {
        // Declaración
        val minutos: Int
        val segundos: Int
        val premio: Int

        // Inicialización
        minutos = segundosAcumulados / 60
        segundos = segundosAcumulados % 60
        premio = calcularAura67(segundosAcumulados)

        // Ejecución
        txtCronometro67.text = String.format("%02d:%02d", minutos, segundos)
        progress67.progress = segundosAcumulados.coerceAtMost(60)
        txtPremio67.text = "✨ $premio Aura"
    }

    private fun abrirRuleta(girar: Boolean): Boolean {
        // Declaración
        val intent: Intent
        val debeAbrir: Boolean

        // Inicialización
        intent = Intent(this, RuletaActivity::class.java)
        debeAbrir = !abriendoRuleta

        // Ejecución
        if (debeAbrir) {
            abriendoRuleta = true
            intent.putExtra(RuletaActivity.GIRAR_AL_ABRIR, girar)
            startActivity(intent)
        }
        return debeAbrir
    }

    companion object {
        private const val TIEMPO_SIN_MOVIMIENTO_MS = 1800L

        fun calcularAura67(segundos: Int): Int {
            // Declaración
            val resultado: Int

            // Ejecución
            if (segundos < 60) {
                resultado = 0
            } else {
                val exponente: Double = (segundos - 60) / 60.0
                val calculado: Int = (1000.0 * 2.0.pow(exponente)).roundToInt()
                resultado = calculado.coerceAtMost(1_000_000)
            }
            return resultado
        }
    }
}
