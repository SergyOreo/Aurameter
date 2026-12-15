package com.example.holamundo2026.db

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore

/** Registro e inicio de sesión con Firebase Auth + perfil del usuario en Firestore (usuarios/{uid}). */
class UsuarioFBHelper {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    val usuarioActual get() = auth.currentUser

    fun registrar(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: return@addOnSuccessListener onFailure("No se obtuvo el usuario")
                val perfil = hashMapOf(
                    "uid" to uid,
                    "email" to email,
                    "auraBalance" to 2450,
                    "fechaRegistro" to System.currentTimeMillis()
                )
                db.collection(COLECCION).document(uid).set(perfil)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onFailure("Cuenta creada, pero falló guardar el perfil: ${it.message}") }
            }
            .addOnFailureListener { onFailure(mensaje(it)) }
    }

    fun iniciarSesion(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(mensaje(it)) }
    }

    fun recuperarPassword(email: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(mensaje(it)) }
    }

    private fun mensaje(e: Exception): String = when ((e as? FirebaseAuthException)?.errorCode) {
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Ese correo ya está registrado"
        "ERROR_WEAK_PASSWORD" -> "La contraseña debe tener al menos 6 caracteres"
        "ERROR_INVALID_EMAIL" -> "Correo no válido"
        "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> "Correo o contraseña incorrectos"
        "ERROR_OPERATION_NOT_ALLOWED" -> "Activa Email/Contraseña en Firebase Console > Authentication"
        else -> e.message ?: "Error desconocido"
    }

    companion object {
        const val COLECCION = "usuarios"
    }
}
