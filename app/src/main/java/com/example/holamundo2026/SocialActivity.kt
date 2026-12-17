package com.example.holamundo2026

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot

class SocialActivity : AppCompatActivity(), View.OnClickListener {

    private val auth = FirebaseAuth.getInstance()
    private val firebase = FBHelper()

    private val jugadores = ArrayList<JugadorInfo>()
    private val amistades = HashMap<String, AmistadInfo>()
    private val grupos = ArrayList<GrupoInfo>()
    private val itemsVisibles = ArrayList<ItemSocial>()

    private lateinit var recyclerSocial: RecyclerView
    private lateinit var adaptador: AdaptadorSocial
    private lateinit var layoutEstadoSocial: LinearLayout
    private lateinit var txtEstadoVacioSocial: TextView
    private lateinit var btnLoginDesdeSocial: View
    private lateinit var txtEstadoSocial: TextView
    private lateinit var btnTabAmigos: MaterialButton
    private lateinit var btnTabEquipos: MaterialButton
    private lateinit var btnCrearEquipo: MaterialButton

    private var pestanaEquipos = false
    private var escuchaJugadores: ListenerRegistration? = null
    private var escuchaAmistades: ListenerRegistration? = null
    private var escuchaGrupos: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_social)
        aplicarInsets(findViewById(R.id.raizSocial))

        recyclerSocial = findViewById(R.id.recyclerViewSocial)
        layoutEstadoSocial = findViewById(R.id.layoutEstadoSocial)
        txtEstadoVacioSocial = findViewById(R.id.txtEstadoVacioSocial)
        btnLoginDesdeSocial = findViewById(R.id.btnLoginDesdeSocial)
        txtEstadoSocial = findViewById(R.id.txtEstadoSocial)
        btnTabAmigos = findViewById(R.id.btnTabAmigos)
        btnTabEquipos = findViewById(R.id.btnTabEquipos)
        btnCrearEquipo = findViewById(R.id.btnCrearEquipo)

        adaptador = AdaptadorSocial(itemsVisibles, object : AccionSocial {
            override fun alPulsarPrincipal(item: ItemSocial) {
                ejecutarAccionPrincipal(item)
            }

            override fun alPulsarSecundaria(item: ItemSocial) {
                ejecutarAccionSecundaria(item)
            }
        })
        recyclerSocial.adapter = adaptador

        findViewById<View>(R.id.btnVolverSocial).setOnClickListener(this)
        btnTabAmigos.setOnClickListener(this)
        btnTabEquipos.setOnClickListener(this)
        btnCrearEquipo.setOnClickListener(this)
        findViewById<View>(R.id.btnChatGeneral).setOnClickListener(this)
        btnLoginDesdeSocial.setOnClickListener(this)
        configurarMenuInferior(SocialActivity::class.java)
        actualizarEstiloTabs()
    }

    override fun onStart() {
        super.onStart()
        RetosDiarios.confirmarAccion(this, auth.currentUser?.uid, RetosDiarios.EVENTO_SOCIAL)
        iniciarEscuchas()
    }

    override fun onStop() {
        super.onStop()
        detenerEscuchas()
    }

    override fun onClick(view: View) {
        if (view.id == R.id.btnVolverSocial) {
            finish()
        } else if (view.id == R.id.btnLoginDesdeSocial) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else if (view.id == R.id.btnTabAmigos) {
            pestanaEquipos = false
            actualizarEstiloTabs()
            refrescarLista()
        } else if (view.id == R.id.btnTabEquipos) {
            pestanaEquipos = true
            actualizarEstiloTabs()
            refrescarLista()
        } else if (view.id == R.id.btnChatGeneral) {
            abrirChat("general", "Chat del equipo")
        } else if (view.id == R.id.btnCrearEquipo) {
            mostrarDialogoCrearEquipo()
        }
    }

    private fun actualizarEstiloTabs() {
        val morado: Int = ContextCompat.getColor(this, R.color.aura_purple)
        val blanco: Int = ContextCompat.getColor(this, R.color.white)
        if (pestanaEquipos) {
            btnTabAmigos.setBackgroundColor(blanco)
            btnTabAmigos.setTextColor(morado)
            btnTabEquipos.setBackgroundColor(morado)
            btnTabEquipos.setTextColor(blanco)
            btnCrearEquipo.visibility = if (auth.currentUser != null) View.VISIBLE else View.GONE
        } else {
            btnTabAmigos.setBackgroundColor(morado)
            btnTabAmigos.setTextColor(blanco)
            btnTabEquipos.setBackgroundColor(blanco)
            btnTabEquipos.setTextColor(morado)
            btnCrearEquipo.visibility = View.GONE
        }
    }

    private fun iniciarEscuchas() {
        // Declaración
        val uid: String?

        // Inicialización
        uid = auth.currentUser?.uid
        detenerEscuchas()

        // Ejecución
        if (uid == null) {
            jugadores.clear()
            amistades.clear()
            grupos.clear()
            itemsVisibles.clear()
            adaptador.notifyDataSetChanged()
            recyclerSocial.visibility = View.GONE
            btnCrearEquipo.visibility = View.GONE
            layoutEstadoSocial.visibility = View.VISIBLE
            btnLoginDesdeSocial.visibility = View.VISIBLE
            txtEstadoVacioSocial.text = "Inicia sesión para agregar amigos, formar equipos y chatear."
            txtEstadoSocial.text = "● Sin sesión"
        } else {
            txtEstadoSocial.text = "● En vivo"
            btnLoginDesdeSocial.visibility = View.GONE
            actualizarEstiloTabs()

            escuchaJugadores = firebase.obtenerRanking().addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    cargarJugadores(datos, error, uid)
                }
            })

            escuchaAmistades = firebase.obtenerAmistades(uid).addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    cargarAmistades(datos, error, uid)
                }
            })

            escuchaGrupos = firebase.obtenerGrupos(uid).addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    cargarGrupos(datos, error)
                }
            })
        }
    }

    private fun detenerEscuchas() {
        escuchaJugadores?.remove()
        escuchaJugadores = null
        escuchaAmistades?.remove()
        escuchaAmistades = null
        escuchaGrupos?.remove()
        escuchaGrupos = null
    }

    private fun cargarJugadores(datos: QuerySnapshot?, error: FirebaseFirestoreException?, uidPropio: String) {
        jugadores.clear()
        if (error == null && datos != null) {
            for (doc in datos.documents) {
                if (doc.id != uidPropio) {
                    val nombre: String = doc.getString("nombre") ?: doc.id
                    val aura: Long = doc.getLong("aura") ?: 0L
                    jugadores.add(JugadorInfo(doc.id, nombre, aura))
                }
            }
        }
        refrescarLista()
    }

    private fun cargarAmistades(datos: QuerySnapshot?, error: FirebaseFirestoreException?, uidPropio: String) {
        amistades.clear()
        if (error != null) {
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                txtEstadoSocial.text = "● Falta regla"
            }
        } else if (datos != null) {
            for (doc in datos.documents) {
                val de: String = doc.getString("de") ?: ""
                val para: String = doc.getString("para") ?: ""
                val estado: String = doc.getString("estado") ?: "pendiente"
                val otroUid: String = if (de == uidPropio) para else de
                if (otroUid.isNotEmpty()) {
                    amistades[otroUid] = AmistadInfo(doc.id, de, para, estado)
                }
            }
        }
        refrescarLista()
    }

    private fun cargarGrupos(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
        grupos.clear()
        if (error == null && datos != null) {
            for (doc in datos.documents) {
                val nombre: String = doc.getString("nombre") ?: "Equipo"
                val listaRaw = doc.get("miembros") as? List<*>
                val total: Int = listaRaw?.size ?: 1
                grupos.add(GrupoInfo(doc.id, nombre, total))
            }
        }
        refrescarLista()
    }

    private fun refrescarLista() {
        // Declaración
        val uid: String?

        // Inicialización
        uid = auth.currentUser?.uid
        itemsVisibles.clear()

        // Ejecución
        if (uid != null) {
            if (pestanaEquipos) {
                for (grupo in grupos) {
                    itemsVisibles.add(
                        ItemSocial(
                            id = grupo.id,
                            tipo = TIPO_GRUPO,
                            avatar = "🛡️",
                            titulo = grupo.nombre,
                            subtitulo = "${grupo.totalMiembros} miembros · Chat grupal",
                            textoPrincipal = "💬 Chat",
                            textoSecundario = null
                        )
                    )
                }
            } else {
                for (jugador in jugadores) {
                    val relacion: AmistadInfo? = amistades[jugador.uid]
                    if (relacion != null && relacion.estado == "pendiente" && relacion.para == uid) {
                        itemsVisibles.add(
                            ItemSocial(
                                id = jugador.uid,
                                tipo = TIPO_SOLICITUD_RECIBIDA,
                                avatar = "📩",
                                titulo = jugador.nombre,
                                subtitulo = "Quiere ser tu amigo · ${jugador.aura} Aura",
                                textoPrincipal = "Aceptar",
                                textoSecundario = "Rechazar",
                                parId = relacion.parId
                            )
                        )
                    }
                }
                for (jugador in jugadores) {
                    val relacion: AmistadInfo? = amistades[jugador.uid]
                    if (relacion != null && relacion.estado == "aceptada") {
                        itemsVisibles.add(
                            ItemSocial(
                                id = jugador.uid,
                                tipo = TIPO_AMIGO,
                                avatar = "🤝",
                                titulo = jugador.nombre,
                                subtitulo = "Amigo · ${jugador.aura} Aura",
                                textoPrincipal = "💬 Chat",
                                textoSecundario = null,
                                parId = relacion.parId
                            )
                        )
                    }
                }
                for (jugador in jugadores) {
                    val relacion: AmistadInfo? = amistades[jugador.uid]
                    if (relacion == null) {
                        itemsVisibles.add(
                            ItemSocial(
                                id = jugador.uid,
                                tipo = TIPO_DESCONOCIDO,
                                avatar = "👤",
                                titulo = jugador.nombre,
                                subtitulo = "Jugador registrado · ${jugador.aura} Aura",
                                textoPrincipal = "+ Amigo",
                                textoSecundario = null
                            )
                        )
                    } else if (relacion.estado == "pendiente" && relacion.de == uid) {
                        itemsVisibles.add(
                            ItemSocial(
                                id = jugador.uid,
                                tipo = TIPO_SOLICITUD_ENVIADA,
                                avatar = "⏳",
                                titulo = jugador.nombre,
                                subtitulo = "Solicitud enviada",
                                textoPrincipal = "Cancelar",
                                textoSecundario = null,
                                parId = relacion.parId
                            )
                        )
                    }
                }
            }

            adaptador.notifyDataSetChanged()
            if (itemsVisibles.isEmpty()) {
                recyclerSocial.visibility = View.GONE
                layoutEstadoSocial.visibility = View.VISIBLE
                txtEstadoVacioSocial.text = if (pestanaEquipos) {
                    "Todavía no formas parte de ningún equipo.\nCrea uno con el botón de arriba."
                } else {
                    "No hay otros jugadores disponibles todavía."
                }
            } else {
                recyclerSocial.visibility = View.VISIBLE
                layoutEstadoSocial.visibility = View.GONE
            }
        }
    }

    private fun ejecutarAccionPrincipal(item: ItemSocial) {
        // Declaración
        val uid: String?

        // Inicialización
        uid = auth.currentUser?.uid

        // Ejecución
        if (uid != null) {
            if (item.tipo == TIPO_DESCONOCIDO) {
                firebase.enviarSolicitudAmistad(uid, item.id)
                    .addOnCompleteListener(this, object : OnCompleteListener<Void> {
                        override fun onComplete(tarea: Task<Void>) {
                            if (tarea.isSuccessful) {
                                Toast.makeText(this@SocialActivity, "Solicitud enviada a ${item.titulo}", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@SocialActivity, "No se pudo enviar. Revisa las reglas de Firebase.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    })
            } else if (item.tipo == TIPO_SOLICITUD_RECIBIDA && item.parId != null) {
                firebase.aceptarSolicitudAmistad(item.parId)
                    .addOnCompleteListener(this, object : OnCompleteListener<Void> {
                        override fun onComplete(tarea: Task<Void>) {
                            if (tarea.isSuccessful) {
                                Toast.makeText(this@SocialActivity, "¡Ahora eres amigo de ${item.titulo}!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    })
            } else if (item.tipo == TIPO_SOLICITUD_ENVIADA && item.parId != null) {
                firebase.eliminarAmistad(item.parId)
            } else if (item.tipo == TIPO_AMIGO) {
                val sala: String = if (uid < item.id) "priv_${uid}_${item.id}" else "priv_${item.id}_$uid"
                abrirChat(sala, "💬 ${item.titulo}")
            } else if (item.tipo == TIPO_GRUPO) {
                abrirChat("grupo_${item.id}", "🛡️ ${item.titulo}")
            }
        }
    }

    private fun ejecutarAccionSecundaria(item: ItemSocial) {
        if (item.tipo == TIPO_SOLICITUD_RECIBIDA && item.parId != null) {
            firebase.eliminarAmistad(item.parId)
        }
    }

    private fun abrirChat(salaId: String, titulo: String) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra(ChatActivity.EXTRA_SALA_ID, salaId)
        intent.putExtra(ChatActivity.EXTRA_TITULO_SALA, titulo)
        startActivity(intent)
    }

    private fun mostrarDialogoCrearEquipo() {
        // Declaración
        val uid: String?
        val amigosActuales: ArrayList<JugadorInfo>

        // Inicialización
        uid = auth.currentUser?.uid
        amigosActuales = ArrayList()

        // Ejecución
        if (uid != null) {
            for (jugador in jugadores) {
                val relacion: AmistadInfo? = amistades[jugador.uid]
                if (relacion != null && relacion.estado == "aceptada") {
                    amigosActuales.add(jugador)
                }
            }
            if (amigosActuales.isEmpty()) {
                Toast.makeText(this, "Primero agrega al menos un amigo para formar un equipo.", Toast.LENGTH_LONG).show()
            } else {
                val nombres = arrayOfNulls<String>(amigosActuales.size)
                for (i in amigosActuales.indices) {
                    nombres[i] = amigosActuales[i].nombre
                }
                val seleccionados = BooleanArray(amigosActuales.size)
                val layout = LinearLayout(this)
                layout.orientation = LinearLayout.VERTICAL
                layout.setPadding(48, 24, 48, 8)
                val inputNombre = EditText(this)
                inputNombre.hint = "Nombre del equipo"
                layout.addView(inputNombre)

                AlertDialog.Builder(this)
                    .setTitle("Crear equipo y chat grupal")
                    .setView(layout)
                    .setMultiChoiceItems(nombres, seleccionados, object : DialogInterface.OnMultiChoiceClickListener {
                        override fun onClick(dialog: DialogInterface, which: Int, isChecked: Boolean) {
                            seleccionados[which] = isChecked
                        }
                    })
                    .setPositiveButton("Crear", object : DialogInterface.OnClickListener {
                        override fun onClick(dialog: DialogInterface, which: Int) {
                            val nombreEquipo: String = inputNombre.text.toString().trim()
                            val miembros = ArrayList<String>()
                            miembros.add(uid)
                            for (i in amigosActuales.indices) {
                                if (seleccionados[i]) {
                                    miembros.add(amigosActuales[i].uid)
                                }
                            }
                            if (nombreEquipo.isEmpty() || miembros.size < 2) {
                                Toast.makeText(this@SocialActivity, "Pon un nombre y elige al menos 1 amigo.", Toast.LENGTH_SHORT).show()
                            } else {
                                firebase.crearGrupo(nombreEquipo, uid, miembros)
                                    .addOnCompleteListener(this@SocialActivity, object : OnCompleteListener<DocumentReference> {
                                        override fun onComplete(tarea: Task<DocumentReference>) {
                                            if (tarea.isSuccessful) {
                                                Toast.makeText(this@SocialActivity, "Equipo '$nombreEquipo' creado", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(this@SocialActivity, "No se pudo crear el equipo.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    })
                            }
                        }
                    })
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private interface AccionSocial {
        fun alPulsarPrincipal(item: ItemSocial)
        fun alPulsarSecundaria(item: ItemSocial)
    }

    private data class JugadorInfo(val uid: String, val nombre: String, val aura: Long)
    private data class AmistadInfo(val parId: String, val de: String, val para: String, val estado: String)
    private data class GrupoInfo(val id: String, val nombre: String, val totalMiembros: Int)

    private data class ItemSocial(
        val id: String,
        val tipo: Int,
        val avatar: String,
        val titulo: String,
        val subtitulo: String,
        val textoPrincipal: String,
        val textoSecundario: String?,
        val parId: String? = null
    )

    private class AdaptadorSocial(
        private val lista: List<ItemSocial>,
        private val accion: AccionSocial
    ) : RecyclerView.Adapter<AdaptadorSocial.SocialViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SocialViewHolder {
            val vista: View = LayoutInflater.from(parent.context).inflate(R.layout.item_social, parent, false)
            return SocialViewHolder(vista)
        }

        override fun onBindViewHolder(holder: SocialViewHolder, position: Int) {
            val item: ItemSocial = lista[position]
            holder.txtAvatar.text = item.avatar
            holder.txtTitulo.text = item.titulo
            holder.txtSubtitulo.text = item.subtitulo
            holder.btnPrincipal.text = item.textoPrincipal

            if (item.textoSecundario != null) {
                holder.btnSecundaria.visibility = View.VISIBLE
                holder.btnSecundaria.text = item.textoSecundario
            } else {
                holder.btnSecundaria.visibility = View.GONE
            }

            holder.btnPrincipal.setOnClickListener(object : View.OnClickListener {
                override fun onClick(v: View) {
                    accion.alPulsarPrincipal(item)
                }
            })
            holder.btnSecundaria.setOnClickListener(object : View.OnClickListener {
                override fun onClick(v: View) {
                    accion.alPulsarSecundaria(item)
                }
            })
        }

        override fun getItemCount(): Int {
            return lista.size
        }

        class SocialViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val txtAvatar: TextView = itemView.findViewById(R.id.txtAvatarSocial)
            val txtTitulo: TextView = itemView.findViewById(R.id.txtTituloItemSocial)
            val txtSubtitulo: TextView = itemView.findViewById(R.id.txtSubtituloItemSocial)
            val btnPrincipal: MaterialButton = itemView.findViewById(R.id.btnAccionPrincipalSocial)
            val btnSecundaria: MaterialButton = itemView.findViewById(R.id.btnAccionSecundariaSocial)
        }
    }

    companion object {
        private const val TIPO_AMIGO = 1
        private const val TIPO_SOLICITUD_RECIBIDA = 2
        private const val TIPO_SOLICITUD_ENVIADA = 3
        private const val TIPO_DESCONOCIDO = 4
        private const val TIPO_GRUPO = 5
    }
}
