package com.example.holamundo2026.ui.mapa

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.holamundo2026.R
import com.example.holamundo2026.models.Provincia
import com.example.holamundo2026.models.Usuario
import com.google.android.material.card.MaterialCardView

class MapaFragment : Fragment() {

    private lateinit var cardProvincia: MaterialCardView
    private lateinit var txtProvincia: TextView
    private lateinit var txtAuraProvincia: TextView
    private lateinit var txtCrecimientoProvincia: TextView
    private lateinit var txtRankingProvincia: TextView
    private lateinit var txtTopJugador: TextView
    private lateinit var txtTopAura: TextView
    private lateinit var txtTopProvincia: TextView
    private lateinit var contenedorRanking: LinearLayout
    private var btnVolverMapa: Button? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_mapa, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        cardProvincia = view.findViewById(R.id.cardProvincia)
        txtProvincia = view.findViewById(R.id.txtProvincia)
        txtAuraProvincia = view.findViewById(R.id.txtAuraProvincia)
        txtCrecimientoProvincia = view.findViewById(R.id.txtCrecimientoProvincia)
        txtRankingProvincia = view.findViewById(R.id.txtRankingProvincia)
        txtTopJugador = view.findViewById(R.id.txtTopJugador)
        txtTopAura = view.findViewById(R.id.txtTopAura)
        txtTopProvincia = view.findViewById(R.id.txtTopProvincia)
        contenedorRanking = view.findViewById(R.id.contenedorRanking)
        btnVolverMapa = view.findViewById(R.id.btnVolverMapa)

        btnVolverMapa?.setOnClickListener {
            activity?.finish()
        }

        cargarRanking()
        cargarTopUsuario()

        actualizarProvincia(
            Provincia(
                nombre = "Madrid",
                aura = 4200000,
                ranking = 1,
                crecimiento = 14
            )
        )
    }

    private fun actualizarProvincia(provincia: Provincia) {
        cardProvincia.animate()
            .alpha(0f)
            .setDuration(150)
            .withEndAction {
                txtProvincia.text = "📍 ${provincia.nombre}"
                txtAuraProvincia.text = "⚡ ${String.format("%,d", provincia.aura)} Aura"
                txtCrecimientoProvincia.text = "🔥 +${provincia.crecimiento}% esta semana"
                txtRankingProvincia.text = "🏆 #${provincia.ranking} Nacional"

                cardProvincia.animate()
                    .alpha(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }

    private fun cargarTopUsuario() {
        val topUsuario = Usuario(
            nombre = "ShadowHunter97",
            auraAportada = 728452,
            provincia = "Madrid"
        )

        txtTopJugador.text = topUsuario.nombre
        txtTopAura.text = "⚡ Aura aportada: ${String.format("%,d", topUsuario.auraAportada)}"
        txtTopProvincia.text = "📍 ${topUsuario.provincia}"
    }

    private fun cargarRanking() {
        val provincias = listOf(
            Provincia("Madrid", 4200000, 1, 14),
            Provincia("Barcelona", 3800000, 2, 11),
            Provincia("Valencia", 1700000, 3, 8),
            Provincia("Sevilla", 1200000, 4, 5),
            Provincia("Málaga", 900000, 5, 3)
        )

        val maxAura = provincias.maxOf { it.aura }
        contenedorRanking.removeAllViews()

        provincias.forEach { provincia ->
            val fila = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 14)
            }

            val texto = TextView(requireContext()).apply {
                text = "${provincia.ranking}. ${provincia.nombre}  •  ${String.format("%,d", provincia.aura)} Aura"
                textSize = 15f
                setTextColor(Color.parseColor("#2D3748"))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 6)
            }

            val barra = ProgressBar(
                requireContext(),
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = maxAura
                progress = provincia.aura
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    24
                )
            }

            when (provincia.ranking) {
                1 -> barra.progressTintList = ColorStateList.valueOf(Color.parseColor("#6C63FF")) // Violeta Aura
                2 -> barra.progressTintList = ColorStateList.valueOf(Color.parseColor("#4ECDC4")) // Turquesa
                3 -> barra.progressTintList = ColorStateList.valueOf(Color.parseColor("#FFD166")) // Amarillo
                else -> barra.progressTintList = ColorStateList.valueOf(Color.parseColor("#CBD5E1")) // Gris suave
            }

            fila.addView(texto)
            fila.addView(barra)

            // Clic en la provincia para actualizar la tarjeta de detalle
            fila.setOnClickListener {
                actualizarProvincia(provincia)
            }

            contenedorRanking.addView(fila)
        }
    }
}
