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
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import kotlin.math.abs
import kotlin.random.Random

class RuletaActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var fbHelper: FBHelper
    private var auraBalance = 2450
    private var currentBet = 100
    private var isSpinning = false
    private var lastAngle = 0f
    private lateinit var textViewAura: TextView
    private lateinit var textViewBet: TextView
    private lateinit var buttonSpin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ruleta)

        dbHelper = DBHelper(this)
        fbHelper = FBHelper()

        // 1. Cargar saldo inicial desde SQLite local
        dbHelper.obtenerUltimoSaldo()?.let {
            auraBalance = it
        }

        // 2. Intentar obtener el saldo más reciente desde Firebase Firestore
        sincronizarAuraDesdeFirebase()

        findViewById<View>(android.R.id.content)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        val buttonVolver = findViewById<Button>(R.id.button_volver)
        textViewAura = findViewById(R.id.textViewAura)
        textViewBet = findViewById(R.id.textViewBet)
        val buttonLess = findViewById<Button>(R.id.buttonLess)
        val buttonMore = findViewById<Button>(R.id.buttonMore)
        buttonSpin = findViewById(R.id.buttonSpin)
        val imageViewRuleta = findViewById<ImageView>(R.id.imageViewRuleta)
        val textViewResult = findViewById<TextView>(R.id.textViewResult)

        updateUI()

        // Al pulsar sobre el contador de Aura, navega al Historial (que lee de SQLite)
        textViewAura.setOnClickListener {
            val intent = Intent(this, HistorialActivity::class.java)
            startActivity(intent)
        }

        buttonVolver.setOnClickListener {
            finish()
        }

        buttonLess.setOnClickListener {
            if (!isSpinning && currentBet > 50) {
                currentBet -= 50
                updateUI()
            } else if (currentBet <= 50) {
                Toast.makeText(this, "La apuesta mínima es de 50 Aura", Toast.LENGTH_SHORT).show()
            }
        }

        buttonMore.setOnClickListener {
            if (!isSpinning) {
                if (currentBet + 50 <= auraBalance) {
                    currentBet += 50
                    updateUI()
                } else {
                    Toast.makeText(this, "¡No tienes suficiente Aura!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        buttonSpin.setOnClickListener {
            if (isSpinning) return@setOnClickListener

            if (currentBet > auraBalance) {
                Toast.makeText(this, "¡No tienes suficiente Aura para esta apuesta!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            isSpinning = true
            buttonSpin.isEnabled = false
            buttonLess.isEnabled = false
            buttonMore.isEnabled = false

            val betAmount = currentBet

            // Restamos la apuesta
            auraBalance -= betAmount
            updateUI()
            textViewResult.text = "🌀 ¡La ruleta está girando...! 🌀"

            // Giro aleatorio (de 4 a 8 vueltas completas + ángulo aleatorio)
            val randomDegrees = (Random.nextInt(4, 9) * 360) + Random.nextFloat() * 360f
            val targetAngle = lastAngle + randomDegrees

            val rotateAnimation = RotateAnimation(
                lastAngle,
                targetAngle,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
            ).apply {
                duration = 3200
                fillAfter = true
                interpolator = DecelerateInterpolator()
                setAnimationListener(object : Animation.AnimationListener {
                    override fun onAnimationStart(animation: Animation?) {}

                    override fun onAnimationEnd(animation: Animation?) {
                        lastAngle = targetAngle % 360
                        isSpinning = false
                        buttonSpin.isEnabled = true
                        buttonLess.isEnabled = true
                        buttonMore.isEnabled = true

                        // Determinar resultado aleatorio
                        val outcomes = listOf(
                            Pair(0.0, "💔 ¡Mala suerte! Has perdido tu apuesta."),
                            Pair(0.5, "😐 ¡Casi! Recuperas la mitad (+${(betAmount * 0.5).toInt()} Aura)."),
                            Pair(1.5, "🎉 ¡Bien! Ganas x1.5 (+${(betAmount * 1.5).toInt()} Aura)."),
                            Pair(2.0, "🔥 ¡DOBLE! ¡Has ganado x2 (+${betAmount * 2} Aura)!"),
                            Pair(3.0, "🌟 ¡JACKPOT! ¡Multiplicador x3 (+${betAmount * 3} Aura)! 🌟")
                        )

                        val result = outcomes.random()
                        val wonAmount = (betAmount * result.first).toInt()
                        auraBalance += wonAmount

                        val netChange = wonAmount - betAmount
                        val tipo: String
                        val desc: String

                        if (netChange > 0) {
                            tipo = "GANANCIA"
                            desc = "Ruleta (+$netChange Aura)"
                        } else if (netChange < 0) {
                            tipo = "PÉRDIDA"
                            desc = "Ruleta (-${abs(netChange)} Aura)"
                        } else {
                            tipo = "EMPATE"
                            desc = "Ruleta (Sin cambios)"
                        }

                        // 1. Guardar HISTORIAL de transacciones localmente en SQLite
                        dbHelper.registrarTransaccion(
                            tipo = tipo,
                            cantidad = abs(netChange),
                            descripcion = desc,
                            saldoResultante = auraBalance
                        )

                        // 2. Actualizar los PUNTOS DE AURA (saldo total) en Firebase Firestore
                        try {
                            fbHelper.actualizarAura(auraBalance)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        textViewResult.text = result.second
                        updateUI()

                        if (result.first >= 2.0) {
                            Toast.makeText(this@RuletaActivity, "🎊 ¡Felicidades! Gran victoria", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onAnimationRepeat(animation: Animation?) {}
                })
            }

            imageViewRuleta.startAnimation(rotateAnimation)
        }
    }

    private fun sincronizarAuraDesdeFirebase() {
        try {
            fbHelper.obtenerAuraActual(
                onSuccess = { saldoFB ->
                    if (saldoFB != null) {
                        auraBalance = saldoFB
                        updateUI()
                    }
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        sincronizarAuraDesdeFirebase()
    }

    private fun updateUI() {
        textViewAura.text = "✨ $auraBalance"
        textViewBet.text = "✨ $currentBet"
        buttonSpin.text = "🚀 ¡GIRAR! • $currentBet AURA"
    }
}
