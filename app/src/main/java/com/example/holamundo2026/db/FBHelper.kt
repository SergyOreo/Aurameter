package com.example.holamundo2026.db

import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FBHelper {

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val docAuraRef get() = db.collection("usuario_aura").document("perfil_actual")

    companion object {
        const val FIELD_AURA_BALANCE = "auraBalance"
        const val FIELD_ULTIMA_ACTUALIZACION = "ultimaActualizacion"
        const val FIELD_TIMESTAMP = "timestamp"
    }

    /**
     * Actualiza la cantidad total de puntos de Aura en Firebase Firestore.
     */
    fun actualizarAura(
        nuevoSaldo: Int,
        onSuccess: (() -> Unit)? = null,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        val fechaActual = sdf.format(Date())

        val datos = hashMapOf(
            FIELD_AURA_BALANCE to nuevoSaldo,
            FIELD_ULTIMA_ACTUALIZACION to fechaActual,
            FIELD_TIMESTAMP to System.currentTimeMillis()
        )

        docAuraRef.set(datos)
            .addOnSuccessListener {
                onSuccess?.invoke()
            }
            .addOnFailureListener { e ->
                onFailure?.invoke(e)
            }
    }

    /**
     * Obtiene el total de puntos de Aura registrados en Firebase.
     */
    fun obtenerAuraActual(
        onSuccess: (Int?) -> Unit,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        docAuraRef.get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val saldo = document.getLong(FIELD_AURA_BALANCE)?.toInt()
                    onSuccess(saldo)
                } else {
                    onSuccess(null)
                }
            }
            .addOnFailureListener { e ->
                onFailure?.invoke(e)
            }
    }
}
