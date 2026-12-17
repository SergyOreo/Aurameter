package com.example.holamundo2026

import android.content.Context
import android.content.SharedPreferences
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import java.time.LocalDate
import java.time.ZoneId

object RetosDiarios {

    const val EVENTO_RULETA = "reto_ruleta"
    const val EVENTO_APUESTA_100 = "reto_apuesta_100"
    const val EVENTO_MOVIMIENTO_67 = "reto_movimiento_67"
    const val EVENTO_TOP_ESPANA = "reto_top_espana"
    const val EVENTO_SOCIAL = "reto_social"
    const val EVENTO_CHAT = "reto_chat"
    const val EVENTO_HISTORIAL = "reto_historial"

    const val RECOMPENSA_RETO = 50
    const val BONUS_TRES_RETOS = 100

    private val zona = ZoneId.of("Europe/Madrid")

    data class DefinicionReto(
        val id: String,
        val titulo: String,
        val recompensa: Int
    )

    private var catalogoApp = listOf(
        DefinicionReto(EVENTO_RULETA, "Gira la ruleta 1 vez", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_MOVIMIENTO_67, "Completa 1 minuto de Movimiento 67", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_TOP_ESPANA, "Consulta el Top España", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_SOCIAL, "Visita el apartado Social", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_CHAT, "Envía un mensaje en Social", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_HISTORIAL, "Revisa tu historial de Aura", RECOMPENSA_RETO),
        DefinicionReto(EVENTO_APUESTA_100, "Apuesta 100 o más Aura en la ruleta", RECOMPENSA_RETO)
    )

    fun obtenerRetosDeHoy(dia: LocalDate = LocalDate.now(zona)): List<DefinicionReto> {
        // Declaración
        val inicio: Int
        val resultado: ArrayList<DefinicionReto>

        // Inicialización
        inicio = Math.floorMod(dia.toEpochDay(), catalogoApp.size.toLong()).toInt()
        resultado = ArrayList()

        // Ejecución
        for (posicion in 0 until 3) {
            resultado.add(catalogoApp[(inicio + posicion) % catalogoApp.size])
        }
        return resultado
    }

    fun estaCompletadoHoy(context: Context, uid: String?, retoId: String): Boolean {
        // Declaración
        val prefs: SharedPreferences
        val dia: String

        // Inicialización
        prefs = preferencias(context, uid)
        dia = LocalDate.now(zona).toString()

        // Ejecución
        return prefs.getBoolean("${dia}|$retoId", false)
    }


    fun cargar(context: Context, uid: String?, alActualizar: Runnable) {
        FBHelper().obtenerRetos().addOnCompleteListener(object : OnCompleteListener<com.google.firebase.firestore.DocumentSnapshot> {
            override fun onComplete(tarea: Task<com.google.firebase.firestore.DocumentSnapshot>) {
                // Declaración
                val datos: org.json.JSONArray?
                val catalogo: ArrayList<DefinicionReto>
                val permitidos: Set<String>
                val ids: HashSet<String>

                // Inicialización
                datos = if (tarea.isSuccessful) {
                    try {
                        org.json.JSONArray(tarea.result.getString("catalogoJson") ?: "[]")
                    } catch (error: org.json.JSONException) {
                        null
                    }
                } else null
                catalogo = ArrayList()
                ids = HashSet()
                permitidos = setOf(EVENTO_RULETA, EVENTO_MOVIMIENTO_67, EVENTO_TOP_ESPANA,
                    EVENTO_SOCIAL, EVENTO_CHAT, EVENTO_HISTORIAL, EVENTO_APUESTA_100)

                // Ejecución
                if (datos != null) {
                    for (posicion in 0 until datos.length()) {
                        val dato: org.json.JSONObject? = datos.optJSONObject(posicion)
                        val id: String = dato?.optString("id") ?: ""
                        val titulo: String = dato?.optString("titulo") ?: ""
                        val recompensa: Int = dato?.optInt("recompensa") ?: 0
                        if (id in permitidos && titulo.isNotBlank() && recompensa in 1..1000 && ids.add(id)) {
                            catalogo.add(DefinicionReto(id, titulo, recompensa))
                        }
                    }
                    if (catalogo.size >= 4) {
                        catalogoApp = catalogo
                    }
                }
                alActualizar.run()
            }
        })
        if (uid != null) {
            FBHelper().obtenerCobros(uid).get().addOnCompleteListener(
                object : OnCompleteListener<com.google.firebase.firestore.QuerySnapshot> {
                    override fun onComplete(tarea: Task<com.google.firebase.firestore.QuerySnapshot>) {
                        if (tarea.isSuccessful) {
                            for (documento in tarea.result.documents) {
                                preferencias(context, uid).edit().putBoolean(documento.id, true).apply()
                            }
                            alActualizar.run()
                        }
                    }
                })
        }
        PremiosPendientes.procesar(context)
    }

    fun confirmarAccion(context: Context, uid: String?, eventoId: String) {
        // Declaración
        val dia: LocalDate
        val retos: List<DefinicionReto>
        val requisitos: ArrayList<String>
        val prefs: SharedPreferences
        val pendientes: SharedPreferences
        var completos: Boolean

        // Inicialización
        dia = LocalDate.now(zona)
        retos = obtenerRetosDeHoy(dia)
        requisitos = ArrayList()
        prefs = preferencias(context, uid)
        pendientes = context.getSharedPreferences("premios_pendientes_" + uid, Context.MODE_PRIVATE)
        completos = true

        // Ejecución
        for (reto in retos) {
            val clave: String = "${dia}|${reto.id}"
            requisitos.add(clave)
            if (reto.id == eventoId && !prefs.getBoolean(clave, false)) {
                if (uid == null) {
                    prefs.edit().putBoolean(clave, true).apply()
                } else {
                    PremiosPendientes.agregar(context, uid, clave, reto.recompensa, "Reto: ${reto.titulo}")
                }
            }
        }
        for (clave in requisitos) {
            if (!prefs.getBoolean(clave, false) && !pendientes.contains(clave)) {
                completos = false
            }
        }
        if (uid != null && completos && !prefs.getBoolean("${dia}|bonus_3", false)) {
            PremiosPendientes.agregar(context, uid, "${dia}|bonus_3", BONUS_TRES_RETOS,
                "Bonus 3/3", requisitos)
        }
    }

    private fun preferencias(context: Context, uid: String?): SharedPreferences {
        return context.getSharedPreferences("retos_app_" + (uid ?: "invitado"), Context.MODE_PRIVATE)
    }
}
