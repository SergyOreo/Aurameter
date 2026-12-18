package com.example.holamundo2026.db

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source

class FBHelper {
    private val db = FirebaseFirestore.getInstance()

    fun obtenerPerfil(uid: String): Task<DocumentSnapshot> {
        return db.collection("jugadores").document(uid).get(Source.SERVER)
    }

    fun observarPerfil(uid: String, escucha: EventListener<DocumentSnapshot>): ListenerRegistration {
        return db.collection("jugadores").document(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE, escucha)
    }

    fun obtenerRanking(): Query {
        return db.collection("jugadores").orderBy("aura", Query.Direction.DESCENDING)
    }

    fun obtenerRetos(): Task<DocumentSnapshot> {
        return db.collection("configuracion").document("retos").get()
    }

    fun obtenerMensajesSala(salaId: String): Query {
        return db.collection("chats").document(salaId)
            .collection("mensajes")
            .orderBy("fecha", Query.Direction.ASCENDING)
            .limitToLast(100)
    }

    fun enviarMensajeSala(salaId: String, uid: String, nombre: String, texto: String): Task<DocumentReference> {
        // Declaración
        val datos: HashMap<String, Any>

        // Inicialización
        datos = hashMapOf(
            "uid" to uid,
            "nombre" to nombre,
            "texto" to texto,
            "fecha" to FieldValue.serverTimestamp()
        )

        // Ejecución
        return db.collection("chats").document(salaId)
            .collection("mensajes")
            .add(datos)
    }

    fun obtenerAmistades(uid: String): Query {
        return db.collection("amistades").whereArrayContains("participantes", uid)
    }

    fun enviarSolicitudAmistad(deUid: String, paraUid: String): Task<Void> {
        // Declaración
        val parId: String
        val participantes: List<String>
        val datos: HashMap<String, Any>

        // Inicialización
        parId = if (deUid < paraUid) "${deUid}_$paraUid" else "${paraUid}_$deUid"
        participantes = if (deUid < paraUid) listOf(deUid, paraUid) else listOf(paraUid, deUid)
        datos = hashMapOf(
            "de" to deUid,
            "para" to paraUid,
            "participantes" to participantes,
            "estado" to "pendiente",
            "fecha" to FieldValue.serverTimestamp()
        )

        // Ejecución
        return db.collection("amistades").document(parId).set(datos)
    }

    fun aceptarSolicitudAmistad(parId: String): Task<Void> {
        return db.collection("amistades").document(parId).update("estado", "aceptada")
    }

    fun eliminarAmistad(parId: String): Task<Void> {
        return db.collection("amistades").document(parId).delete()
    }

    fun obtenerGrupos(uid: String): Query {
        return db.collection("grupos").whereArrayContains("miembros", uid)
    }

    fun crearGrupo(nombre: String, creadorUid: String, miembros: List<String>): Task<DocumentReference> {
        // Declaración
        val datos: HashMap<String, Any>

        // Inicialización
        datos = hashMapOf(
            "nombre" to nombre,
            "creador" to creadorUid,
            "miembros" to miembros,
            "fecha" to FieldValue.serverTimestamp()
        )

        // Ejecución
        return db.collection("grupos").add(datos)
    }


    data class Cobro(val saldo: Int, val cantidadNueva: Int)

    fun cobrarPremio(uid: String, id: String, cantidad: Int, requisitos: List<String>): Task<Cobro> {
        // Declaración
        val perfil: DocumentReference
        val recibo: DocumentReference

        // Inicialización
        perfil = db.collection("jugadores").document(uid)
        recibo = perfil.collection("recompensas").document(id)

        // Ejecución
        return db.runTransaction(object : com.google.firebase.firestore.Transaction.Function<Cobro> {
            override fun apply(transaction: com.google.firebase.firestore.Transaction): Cobro {
                // Declaración
                val saldo: Long
                val existe: Boolean
                var completos: Boolean
                val total: Int
                val nuevoSaldo: Int

                // Inicialización
                saldo = transaction.get(perfil).getLong("aura") ?: throw IllegalStateException("Perfil sin saldo")
                existe = transaction.get(recibo).exists()
                completos = true

                // Ejecución
                for (requisito in requisitos) {
                    if (!transaction.get(perfil.collection("recompensas").document(requisito)).exists()) {
                        completos = false
                    }
                }
                check(completos) { "Hay retos pendientes de confirmar" }
                check(cantidad > 0) { "Premio inválido" }
                total = if (existe) 0 else cantidad
                nuevoSaldo = Math.toIntExact(saldo + total)
                if (!existe) {
                    transaction.set(recibo, mapOf("cantidad" to cantidad, "fecha" to FieldValue.serverTimestamp()))
                    transaction.update(perfil, "aura", nuevoSaldo)
                }
                return Cobro(nuevoSaldo, total)
            }
        })
    }

    fun obtenerCobros(uid: String): Query {
        return db.collection("jugadores").document(uid).collection("recompensas")
    }

    fun actualizarUbicacion(uid: String, latitud: Double, longitud: Double): Task<Void> {
        return db.collection("jugadores").document(uid).update(
            mapOf("latitud" to latitud, "longitud" to longitud,
                "ubicacionActualizada" to FieldValue.serverTimestamp()))
    }

    fun registrarGiro(uid: String, apuesta: Int, premio: Int): Task<Int> {
        // Declaración
        val perfil: com.google.firebase.firestore.DocumentReference

        // Inicialización
        perfil = db.collection("jugadores").document(uid)

        // Ejecución
        return db.runTransaction(object : com.google.firebase.firestore.Transaction.Function<Int> {
            override fun apply(transaction: com.google.firebase.firestore.Transaction): Int {
                // Declaración
                val saldo: Long
                val nuevoSaldo: Int

                // Inicialización
                saldo = transaction.get(perfil).getLong("aura")
                    ?: throw IllegalStateException("Perfil sin saldo")

                // Ejecución
                check(apuesta in 50..saldo) { "Saldo insuficiente" }
                nuevoSaldo = Math.toIntExact(saldo - apuesta + premio)
                transaction.update(perfil, "aura", nuevoSaldo)
                return nuevoSaldo
            }
        })
    }

    fun sumarAura(uid: String, cantidad: Int): Task<Int> {
        // Declaración
        val perfil: com.google.firebase.firestore.DocumentReference

        // Inicialización
        perfil = db.collection("jugadores").document(uid)

        // Ejecución
        return db.runTransaction(object : com.google.firebase.firestore.Transaction.Function<Int> {
            override fun apply(transaction: com.google.firebase.firestore.Transaction): Int {
                // Declaración
                val saldo: Long
                val nuevoSaldo: Int

                // Inicialización
                saldo = transaction.get(perfil).getLong("aura")
                    ?: throw IllegalStateException("Perfil sin saldo")

                // Ejecución
                check(cantidad > 0) { "Cantidad inválida" }
                nuevoSaldo = Math.toIntExact(saldo + cantidad)
                transaction.update(perfil, "aura", nuevoSaldo)
                return nuevoSaldo
            }
        })
    }
}
