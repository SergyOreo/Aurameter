package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import java.text.SimpleDateFormat
import java.util.Locale

class ChatActivity : AppCompatActivity(), View.OnClickListener {

    private val auth = FirebaseAuth.getInstance()
    private val firebase = FBHelper()
    private val mensajes = ArrayList<MensajeChat>()
    private val formatoHora = SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-ES"))

    private lateinit var recyclerChat: RecyclerView
    private lateinit var adaptadorChat: AdaptadorChat
    private lateinit var layoutEstadoChat: LinearLayout
    private lateinit var txtEstadoVacioChat: TextView
    private lateinit var btnLoginDesdeChat: View
    private lateinit var txtParticipantesChat: TextView
    private lateinit var txtEstadoChat: TextView
    private lateinit var etMensajeChat: EditText
    private lateinit var btnEnviarChat: MaterialButton
    private lateinit var cardEntradaChat: View

    private var escuchaMensajes: ListenerRegistration? = null
    private var escuchaParticipantes: ListenerRegistration? = null
    private var nombreActual: String = ""
    private var enviando: Boolean = false
    private var salaId: String = SALA_GENERAL
    private var tituloSala: String = "Chat"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        aplicarInsets(findViewById(R.id.raizChat))

        salaId = intent.getStringExtra(EXTRA_SALA_ID) ?: SALA_GENERAL
        tituloSala = intent.getStringExtra(EXTRA_TITULO_SALA) ?: "💬 CHAT EQUIPO"
        findViewById<TextView>(R.id.txtTituloChat).text = tituloSala

        recyclerChat = findViewById(R.id.recyclerViewChat)
        layoutEstadoChat = findViewById(R.id.layoutEstadoChat)
        txtEstadoVacioChat = findViewById(R.id.txtEstadoVacioChat)
        btnLoginDesdeChat = findViewById(R.id.btnLoginDesdeChat)
        txtParticipantesChat = findViewById(R.id.txtParticipantesChat)
        txtEstadoChat = findViewById(R.id.txtEstadoChat)
        etMensajeChat = findViewById(R.id.etMensajeChat)
        btnEnviarChat = findViewById(R.id.btnEnviarChat)
        cardEntradaChat = findViewById(R.id.cardEntradaChat)

        adaptadorChat = AdaptadorChat(mensajes, auth.currentUser?.uid ?: "")
        recyclerChat.adapter = adaptadorChat

        findViewById<View>(R.id.btnVolverChat).setOnClickListener(this)
        btnEnviarChat.setOnClickListener(this)
        btnLoginDesdeChat.setOnClickListener(this)
        configurarMenuInferior(ChatActivity::class.java)
    }

    override fun onStart() {
        super.onStart()
        iniciarChat()
    }

    override fun onStop() {
        super.onStop()
        detenerEscuchas()
    }

    override fun onClick(view: View) {
        if (view.id == R.id.btnVolverChat) {
            finish()
        } else if (view.id == R.id.btnLoginDesdeChat) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else if (view.id == R.id.btnEnviarChat) {
            enviarMensaje()
        }
    }

    private fun iniciarChat() {
        // Declaración
        val uid: String?

        // Inicialización
        uid = auth.currentUser?.uid
        detenerEscuchas()

        // Ejecución
        if (uid == null) {
            mensajes.clear()
            adaptadorChat.actualizarUid("")
            adaptadorChat.notifyDataSetChanged()
            recyclerChat.visibility = View.GONE
            cardEntradaChat.visibility = View.GONE
            layoutEstadoChat.visibility = View.VISIBLE
            btnLoginDesdeChat.visibility = View.VISIBLE
            txtEstadoVacioChat.text = "Inicia sesión con tu cuenta registrada para chatear con el equipo."
            txtParticipantesChat.text = "Solo usuarios registrados"
            txtEstadoChat.text = "● Sin sesión"
        } else {
            nombreActual = auth.currentUser?.email?.substringBefore("@") ?: "Jugador"
            adaptadorChat.actualizarUid(uid)
            cardEntradaChat.visibility = View.VISIBLE
            btnLoginDesdeChat.visibility = View.GONE
            txtEstadoChat.text = "● En vivo"

            firebase.obtenerPerfil(uid).addOnCompleteListener(this, object : OnCompleteListener<DocumentSnapshot> {
                override fun onComplete(tarea: Task<DocumentSnapshot>) {
                    if (tarea.isSuccessful) {
                        val nombrePerfil: String? = tarea.result.getString("nombre")
                        if (!nombrePerfil.isNullOrBlank()) {
                            nombreActual = nombrePerfil
                        }
                    }
                }
            })

            escuchaParticipantes = firebase.obtenerRanking().addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    actualizarParticipantes(datos, error)
                }
            })

            escuchaMensajes = firebase.obtenerMensajesSala(salaId).addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    actualizarMensajes(datos, error)
                }
            })
        }
    }

    private fun detenerEscuchas() {
        escuchaMensajes?.remove()
        escuchaMensajes = null
        escuchaParticipantes?.remove()
        escuchaParticipantes = null
    }

    private fun actualizarParticipantes(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
        if (error != null || datos == null) {
            txtParticipantesChat.text = "Equipo Aurameter"
        } else if (datos.isEmpty) {
            txtParticipantesChat.text = "Sin cuentas registradas"
        } else {
            val nombres = StringBuilder()
            for (i in 0 until datos.documents.size) {
                val nombre: String = datos.documents[i].getString("nombre") ?: datos.documents[i].id
                if (i > 0) {
                    nombres.append(" · ")
                }
                nombres.append(nombre)
            }
            txtParticipantesChat.text = nombres.toString()
        }
    }

    private fun actualizarMensajes(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
        mensajes.clear()
        if (error != null || datos == null) {
            adaptadorChat.notifyDataSetChanged()
            recyclerChat.visibility = View.GONE
            layoutEstadoChat.visibility = View.VISIBLE
            if (error?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                txtEstadoVacioChat.text = "Falta publicar la regla de /chat en Firebase (firestore.rules)."
                txtEstadoChat.text = "● Sin permiso"
            } else {
                txtEstadoVacioChat.text = "No se pudo conectar al chat en este momento."
            }
        } else if (datos.isEmpty) {
            adaptadorChat.notifyDataSetChanged()
            recyclerChat.visibility = View.GONE
            layoutEstadoChat.visibility = View.VISIBLE
            txtEstadoVacioChat.text = "Aún no hay mensajes. ¡Escribe el primero!"
        } else {
            for (doc in datos.documents) {
                val uidMsg: String = doc.getString("uid") ?: ""
                val autor: String = doc.getString("nombre") ?: "Jugador"
                val texto: String = doc.getString("texto") ?: ""
                val marca: Timestamp? = doc.getTimestamp("fecha")
                val hora: String = if (marca != null) formatoHora.format(marca.toDate()) else "Ahora"
                mensajes.add(MensajeChat(uidMsg, autor, texto, hora))
            }
            adaptadorChat.notifyDataSetChanged()
            recyclerChat.visibility = View.VISIBLE
            layoutEstadoChat.visibility = View.GONE
            recyclerChat.scrollToPosition(mensajes.size - 1)
            if (datos.metadata.isFromCache) {
                txtEstadoChat.text = "● Caché local"
            } else {
                txtEstadoChat.text = "● En vivo"
            }
        }
    }

    private fun enviarMensaje() {
        // Declaración
        val uid: String?
        val texto: String

        // Inicialización
        uid = auth.currentUser?.uid
        texto = etMensajeChat.text.toString().trim()

        // Ejecución
        if (uid != null && texto.isNotEmpty() && !enviando) {
            enviando = true
            btnEnviarChat.isEnabled = false
            firebase.enviarMensajeSala(salaId, uid, nombreActual, texto)
                .addOnCompleteListener(this, object : OnCompleteListener<DocumentReference> {
                    override fun onComplete(tarea: Task<DocumentReference>) {
                        enviando = false
                        btnEnviarChat.isEnabled = true
                        if (tarea.isSuccessful) {
                            etMensajeChat.setText("")
                            RetosDiarios.confirmarAccion(this@ChatActivity, uid, RetosDiarios.EVENTO_CHAT)
                        } else {
                            Toast.makeText(
                                this@ChatActivity,
                                "No se pudo enviar el mensaje. Revisa permisos o conexión.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                })
        }
    }

    private data class MensajeChat(
        val uid: String,
        val nombre: String,
        val texto: String,
        val hora: String
    )

    private class AdaptadorChat(
        private val lista: List<MensajeChat>,
        private var uidPropio: String
    ) : RecyclerView.Adapter<AdaptadorChat.ChatViewHolder>() {

        fun actualizarUid(nuevoUid: String) {
            uidPropio = nuevoUid
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
            val vista: View = LayoutInflater.from(parent.context).inflate(R.layout.item_mensaje_chat, parent, false)
            return ChatViewHolder(vista)
        }

        override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
            val mensaje: MensajeChat = lista[position]
            val esMio: Boolean = mensaje.uid == uidPropio
            val contexto = holder.itemView.context

            holder.txtAutor.text = if (esMio) "Tú (${mensaje.nombre})" else mensaje.nombre
            holder.txtTexto.text = mensaje.texto
            holder.txtHora.text = mensaje.hora

            if (esMio) {
                holder.contenedor.gravity = Gravity.END
                holder.card.setCardBackgroundColor(ContextCompat.getColor(contexto, R.color.aura_purple))
                holder.card.strokeWidth = 0
                holder.txtAutor.setTextColor(ContextCompat.getColor(contexto, R.color.aura_yellow))
                holder.txtTexto.setTextColor(ContextCompat.getColor(contexto, R.color.white))
                holder.txtHora.setTextColor(ContextCompat.getColor(contexto, R.color.aura_light_gray))
            } else {
                holder.contenedor.gravity = Gravity.START
                holder.card.setCardBackgroundColor(ContextCompat.getColor(contexto, R.color.aura_card_bg))
                holder.card.strokeWidth = (1 * contexto.resources.displayMetrics.density).toInt()
                holder.txtAutor.setTextColor(ContextCompat.getColor(contexto, R.color.aura_purple))
                holder.txtTexto.setTextColor(ContextCompat.getColor(contexto, R.color.aura_dark))
                holder.txtHora.setTextColor(ContextCompat.getColor(contexto, R.color.aura_gray))
            }
        }

        override fun getItemCount(): Int {
            return lista.size
        }

        class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val contenedor: LinearLayout = itemView.findViewById(R.id.contenedorMensajeChat)
            val card: MaterialCardView = itemView.findViewById(R.id.cardBurbujaChat)
            val txtAutor: TextView = itemView.findViewById(R.id.txtAutorChat)
            val txtTexto: TextView = itemView.findViewById(R.id.txtTextoChat)
            val txtHora: TextView = itemView.findViewById(R.id.txtHoraChat)
        }
    }

    companion object {
        const val EXTRA_SALA_ID = "sala_id"
        const val EXTRA_TITULO_SALA = "titulo_sala"
        private const val SALA_GENERAL = "general"
    }
}
