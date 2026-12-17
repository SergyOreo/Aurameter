package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.DecelerateInterpolator
import android.view.animation.RotateAnimation
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlin.math.abs
import kotlin.random.Random

class RuletaActivity : AppCompatActivity(), View.OnClickListener, DetectorSacudida.Receptor {
    companion object {
        const val GIRAR_AL_ABRIR = "girar_al_abrir"
        const val SALDO_INICIAL = 2450
    }

    private lateinit var historial: DBHelper
    private lateinit var detector: DetectorSacudida
    private val firebase = FBHelper()
    private var uid: String? = null
    private var saldo = 0
    private var apuesta = 100
    private var girando = false
    private var listo = false
    private var cargando = false
    private var recuperandoSaldo = false
    private var saldoServidor: Int? = null
    private var escuchaSaldo: ListenerRegistration? = null
    private var activa = false
    private var giroPendiente = false
    private var angulo = 0f
    private lateinit var contador: TextView
    private lateinit var cantidad: TextView
    private lateinit var resultado: TextView
    private lateinit var girar: Button
    private lateinit var menos: Button
    private lateinit var mas: Button
    private lateinit var rueda: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ruleta)
        aplicarInsets(findViewById<View>(android.R.id.content))
        cargarLogo(findViewById(R.id.imageViewRuleta))
        configurarMenuInferior(RuletaActivity::class.java)
        uid = FirebaseAuth.getInstance().currentUser?.uid
        historial = DBHelper(this, uid)
        detector = DetectorSacudida(this, this)
        contador = findViewById(R.id.textViewAura)
        cantidad = findViewById(R.id.textViewBet)
        resultado = findViewById(R.id.textViewResult)
        rueda = findViewById(R.id.imageViewRuleta)
        girar = findViewById(R.id.buttonSpin)
        menos = findViewById(R.id.buttonLess)
        mas = findViewById(R.id.buttonMore)
        contador.setOnClickListener(this)
        girar.setOnClickListener(this)
        menos.setOnClickListener(this)
        mas.setOnClickListener(this)
        findViewById<View>(R.id.button_volver).setOnClickListener(this)
        giroPendiente = savedInstanceState == null && intent.getBooleanExtra(GIRAR_AL_ABRIR, false)
        actualizarPantalla()
        cargarSaldo()
    }

    override fun onResume() {
        super.onResume()
        activa = true
        detector.iniciar()
        observarSaldoParaRecuperar()
        iniciarGiroPendiente()
    }

    override fun onPause() {
        activa = false
        detenerEscuchaSaldo()
        detector.detener()
        super.onPause()
    }

    private fun cargarSaldo() {
        // Declaración
        val jugador: String?

        // Inicialización
        jugador = uid

        // Ejecución
        if (jugador == null) {
            saldo = historial.obtenerUltimoSaldo() ?: SALDO_INICIAL
            listo = true
            actualizarPantalla()
        } else {
            detenerEscuchaSaldo()
            recuperandoSaldo = false
            cargando = true
            actualizarPantalla()
            resultado.text = "Cargando saldo de Firebase…"
            firebase.obtenerPerfil(jugador).addOnCompleteListener(object : OnCompleteListener<DocumentSnapshot> {
                override fun onComplete(task: Task<DocumentSnapshot>) {
                    // Declaración
                    val aura: Long?

                    // Inicialización
                    aura = if (task.isSuccessful) task.result.getLong("aura") else null

                    // Ejecución
                    if (!isDestroyed && !isFinishing) {
                        if (aura == null) {
                            esperarSaldoConfirmado("Esperando conexión para cargar el saldo.")
                        } else {
                            saldoServidor = aura.toInt()
                            if (recuperandoSaldo) {
                                mostrarSaldoConfirmado(aura.toInt())
                            } else if (listo && !girando) {
                                saldo = aura.toInt()
                                actualizarPantalla()
                            }
                        }
                    }
                }
            })
        }
    }

    private fun mostrarSaldoConfirmado(aura: Int) {
        recuperandoSaldo = false
        cargando = false
        listo = true
        saldo = aura
        saldoServidor = aura
        resultado.text = "Pulsa Girar o agita el teléfono."
        actualizarPantalla()
        observarSaldoParaRecuperar()
        iniciarGiroPendiente()
    }

    private fun esperarSaldoConfirmado(mensaje: String) {
        cargando = false
        listo = false
        giroPendiente = false
        recuperandoSaldo = true
        resultado.text = mensaje
        actualizarPantalla()
        observarSaldoParaRecuperar()
    }

    private fun observarSaldoParaRecuperar() {
        // Declaración
        val jugador: String?

        // Inicialización
        jugador = uid

        // Ejecución
        if (activa && escuchaSaldo == null && jugador != null) {
            escuchaSaldo = firebase.observarPerfil(jugador, object : EventListener<DocumentSnapshot> {
                override fun onEvent(perfil: DocumentSnapshot?, error: FirebaseFirestoreException?) {
                    // Declaración
                    val aura: Long?

                    // Inicialización
                    aura = perfil?.getLong("aura")

                    // Ejecución
                    if (activa) {
                        if (error != null) {
                            detenerEscuchaSaldo()
                        } else if (perfil != null && !perfil.metadata.isFromCache &&
                            !perfil.metadata.hasPendingWrites() && aura != null
                        ) {
                            mostrarSaldoConfirmado(aura.toInt())
                        }
                    }
                }
            })
        }
    }

    private fun detenerEscuchaSaldo() {
        escuchaSaldo?.remove()
        escuchaSaldo = null
    }

    private fun iniciarGiroPendiente() {
        if (listo && giroPendiente && activa) {
            giroPendiente = false
            iniciarGiro()
        }
    }

    override fun alSacudir(): Boolean {
        return activa && iniciarGiro()
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.button_volver -> finish()
            R.id.textViewAura -> if (!girando) startActivity(Intent(this, HistorialActivity::class.java))
            R.id.buttonLess -> if (apuesta > 50) {
                apuesta -= 50
                actualizarPantalla()
            }
            R.id.buttonMore -> if (apuesta + 50 <= saldo) {
                apuesta += 50
                actualizarPantalla()
            }
            R.id.buttonSpin -> if (listo) iniciarGiro() else cargarSaldo()
        }
    }

    private fun iniciarGiro(): Boolean {
        // Declaración
        val jugador: String?
        val premio: Int
        val importe: Int
        var iniciado: Boolean

        // Inicialización
        jugador = uid
        importe = apuesta
        iniciado = false

        // Ejecución
        if (!girando && listo) {
            if (importe > saldo) {
                resultado.text = "Aura insuficiente para esa apuesta."
            } else {
                premio = when (Random.nextInt(5)) {
                    0 -> 0
                    1 -> importe / 2
                    2 -> importe + importe / 2
                    3 -> importe * 2
                    else -> importe * 3
                }
                saldoServidor = null
                girando = true
                iniciado = true
                actualizarPantalla()
                if (jugador == null) {
                    registrarResultado(importe, premio, saldo - importe + premio)
                } else {
                    resultado.text = "Registrando el giro…"
                    firebase.registrarGiro(jugador, importe, premio)
                        .addOnCompleteListener(object : OnCompleteListener<Int> {
                            override fun onComplete(task: Task<Int>) {
                                if (task.isSuccessful) {
                                    registrarResultado(importe, premio, task.result)
                                } else if (!isDestroyed && !isFinishing) {
                                    girando = false
                                    esperarSaldoConfirmado("No se confirmó el giro. Esperando conexión para actualizar el saldo.")
                                }
                            }
                        })
                }
            }
        }
        return iniciado
    }

    private fun registrarResultado(importe: Int, premio: Int, nuevoSaldo: Int) {
        // Declaración
        val diferencia: Int
        val tipo: String

        // Inicialización
        diferencia = premio - importe
        tipo = when {
            diferencia > 0 -> "GANANCIA"
            diferencia < 0 -> "PÉRDIDA"
            else -> "EMPATE"
        }

        // Ejecución
        historial.registrarTransaccion(tipo, abs(diferencia), "Ruleta", nuevoSaldo)
        RetosDiarios.confirmarAccion(this, uid, RetosDiarios.EVENTO_RULETA)
        if (importe >= 100) {
            RetosDiarios.confirmarAccion(this, uid, RetosDiarios.EVENTO_APUESTA_100)
        }
        saldo = nuevoSaldo
        if (saldoServidor == null) {
            saldoServidor = nuevoSaldo
        }
        if (!isDestroyed && !isFinishing) {
            animarGiro(importe, premio)
        }
    }

    private fun animarGiro(importe: Int, premio: Int) {
        // Declaración
        val destino: Float
        val animacion: RotateAnimation

        // Inicialización
        destino = angulo + Random.nextInt(4, 9) * 360 + Random.nextFloat() * 360f
        animacion = RotateAnimation(angulo, destino, Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f)

        // Ejecución
        resultado.text = "La ruleta está girando…"
        animacion.duration = 3200
        animacion.fillAfter = true
        animacion.interpolator = DecelerateInterpolator()
        animacion.setAnimationListener(object : Animation.AnimationListener {
            override fun onAnimationStart(animation: Animation?) {}
            override fun onAnimationRepeat(animation: Animation?) {}
            override fun onAnimationEnd(animation: Animation?) {
                angulo = destino % 360
                girando = false
                saldo = saldoServidor ?: saldo
                resultado.text = when {
                    premio == 0 -> "Perdiste la apuesta de $importe Aura."
                    premio < importe -> "Recuperaste $premio Aura."
                    else -> "¡Ganaste $premio Aura!"
                }
                actualizarPantalla()
            }
        })
        rueda.startAnimation(animacion)
    }

    private fun actualizarPantalla() {
        contador.text = if (listo) "✨ $saldo" else "✨ —"
        cantidad.text = "✨ $apuesta"
        girar.text = when {
            cargando -> "Cargando…"
            listo -> "Girar · $apuesta Aura"
            else -> "Reintentar"
        }
        girar.isEnabled = !girando && !cargando
        menos.isEnabled = listo && !girando && apuesta > 50
        mas.isEnabled = listo && !girando && apuesta + 50 <= saldo
    }
}
