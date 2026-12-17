package com.example.holamundo2026

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.holamundo2026.db.DBHelper
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject

object PremiosPendientes {
    private val enCurso = HashSet<String>()
    private val reloj = Handler(Looper.getMainLooper())
    private var revisionProgramada = false

    fun agregar(context: Context, uid: String, id: String, cantidad: Int, descripcion: String,
                requisitos: List<String> = emptyList()) {
        // Declaración
        val prefs: android.content.SharedPreferences
        val datos: JSONObject

        // Inicialización
        prefs = context.getSharedPreferences("premios_pendientes_" + uid, Context.MODE_PRIVATE)
        datos = JSONObject()

        // Ejecución
        datos.put("cantidad", cantidad)
        datos.put("descripcion", descripcion)
        datos.put("requisitos", JSONArray(requisitos))
        check(prefs.edit().putString(id, datos.toString()).commit()) { "No se pudo guardar el premio pendiente" }
        procesar(context.applicationContext)
    }

    fun procesar(context: Context) {
        // Declaración
        val uid: String?
        val prefs: android.content.SharedPreferences

        // Inicialización
        uid = FirebaseAuth.getInstance().currentUser?.uid
        prefs = context.getSharedPreferences("premios_pendientes_" + (uid ?: "invitado"), Context.MODE_PRIVATE)

        // Ejecución
        if (uid != null) {
            for ((id, valor) in prefs.all) {
                if (valor is String && enCurso.add(uid + id)) {
                    cobrar(context.applicationContext, uid, id, JSONObject(valor))
                }
            }
        }
        if (!revisionProgramada && prefs.all.isNotEmpty()) {
            revisionProgramada = true
            reloj.postDelayed(object : Runnable {
                override fun run() {
                    revisionProgramada = false
                    procesar(context.applicationContext)
                }
            }, 10000L)
        }
    }

    private fun cobrar(context: Context, uid: String, id: String, datos: JSONObject) {
        // Declaración
        val requisitos: ArrayList<String>
        val lista: JSONArray

        // Inicialización
        requisitos = ArrayList()
        lista = datos.getJSONArray("requisitos")

        // Ejecución
        for (posicion in 0 until lista.length()) {
            requisitos.add(lista.getString(posicion))
        }
        FBHelper().cobrarPremio(uid, id, datos.getInt("cantidad"), requisitos)
            .addOnCompleteListener(object : OnCompleteListener<FBHelper.Cobro> {
                override fun onComplete(tarea: Task<FBHelper.Cobro>) {
                    enCurso.remove(uid + id)
                    if (tarea.isSuccessful) {
                        context.getSharedPreferences("premios_pendientes_" + uid, Context.MODE_PRIVATE)
                            .edit().remove(id).commit()
                        context.getSharedPreferences("retos_app_" + uid, Context.MODE_PRIVATE)
                            .edit().putBoolean(id, true).apply()
                        if (tarea.result.cantidadNueva > 0) {
                            DBHelper(context, uid).registrarTransaccion("GANANCIA", tarea.result.cantidadNueva,
                                datos.getString("descripcion"), tarea.result.saldo)
                        }
                    }
                }
            })
    }
}
