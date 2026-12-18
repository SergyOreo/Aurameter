package com.example.holamundo2026

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.db.FBHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot

class TopEspanaActivity : AppCompatActivity(), View.OnClickListener {

    private val auth = FirebaseAuth.getInstance()
    private val firebase = FBHelper()
    private val jugadores = ArrayList<JugadorRanking>()

    private lateinit var recyclerRanking: RecyclerView
    private lateinit var adaptadorRanking: AdaptadorRanking
    private lateinit var layoutEstado: LinearLayout
    private lateinit var txtEstadoRanking: TextView
    private lateinit var btnLoginDesdeTop: View
    private lateinit var txtTotalJugadores: TextView
    private lateinit var txtResumenMapa: TextView
    private lateinit var txtEstadoMapa: TextView

    private lateinit var mapaJugadores: MapaJugadores

    private var escuchaRanking: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_top_espana)
        aplicarInsets(findViewById(R.id.raizTopEspana))

        recyclerRanking = findViewById(R.id.recyclerViewRanking)
        layoutEstado = findViewById(R.id.layoutEstadoRanking)
        txtEstadoRanking = findViewById(R.id.txtEstadoRanking)
        btnLoginDesdeTop = findViewById(R.id.btnLoginDesdeTop)
        txtTotalJugadores = findViewById(R.id.txtTotalJugadores)
        txtResumenMapa = findViewById(R.id.txtResumenMapa)
        txtEstadoMapa = findViewById(R.id.txtEstadoMapa)

        adaptadorRanking = AdaptadorRanking(jugadores)
        recyclerRanking.adapter = adaptadorRanking

        findViewById<View>(R.id.btnVolverTop).setOnClickListener(this)
        btnLoginDesdeTop.setOnClickListener(this)
        configurarMenuInferior(TopEspanaActivity::class.java)
        mapaJugadores = MapaJugadores(this)
    }

    override fun onStart() {
        super.onStart()
        RetosDiarios.confirmarAccion(this, auth.currentUser?.uid, RetosDiarios.EVENTO_TOP_ESPANA)
        iniciarEscuchaRanking()
    }

    override fun onStop() {
        super.onStop()
        detenerEscuchaRanking()
        mapaJugadores.detener()
    }

    override fun onClick(view: View) {
        if (view.id == R.id.btnVolverTop) {
            finish()
        } else if (view.id == R.id.btnLoginDesdeTop) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }


    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Declaración
        var concedido: Boolean

        // Inicialización
        concedido = false

        // Ejecución
        for (resultado in grantResults) {
            if (resultado == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                concedido = true
            }
        }
        if (requestCode == MapaJugadores.PERMISO_UBICACION && concedido) {
            mapaJugadores.actualizarMiUbicacion()
        }
    }

    override fun onDestroy() {
        mapaJugadores.cerrar()
        super.onDestroy()
    }

    private fun iniciarEscuchaRanking() {
        detenerEscuchaRanking()
        if (auth.currentUser == null) {
            mapaJugadores.mostrar(null)
            jugadores.clear()
            adaptadorRanking.notifyDataSetChanged()
            recyclerRanking.visibility = View.GONE
            layoutEstado.visibility = View.VISIBLE
            btnLoginDesdeTop.visibility = View.VISIBLE
            txtEstadoRanking.text = "Inicia sesión con tu cuenta para ver el Top España y las ubicaciones en tiempo real."
            txtTotalJugadores.text = "Invitado"
            txtEstadoMapa.text = "● Sin sesión"
            txtResumenMapa.text = "Inicia sesión para consultar cuentas activas en Firebase"
        } else {
            layoutEstado.visibility = View.VISIBLE
            btnLoginDesdeTop.visibility = View.GONE
            txtEstadoRanking.text = "Cargando clasificación desde Firebase…"
            txtEstadoMapa.text = "● En vivo"
            escuchaRanking = firebase.obtenerRanking().addSnapshotListener(object : EventListener<QuerySnapshot> {
                override fun onEvent(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
                    actualizarRanking(datos, error)
                }
            })
        }
    }

    private fun detenerEscuchaRanking() {
        escuchaRanking?.remove()
        escuchaRanking = null
    }

    private fun actualizarRanking(datos: QuerySnapshot?, error: FirebaseFirestoreException?) {
        // Declaración
        var conUbicacion: Int

        // Inicialización
        mapaJugadores.mostrar(datos)
        conUbicacion = 0
        jugadores.clear()

        // Ejecución
        if (error != null || datos == null) {
            adaptadorRanking.notifyDataSetChanged()
            recyclerRanking.visibility = View.GONE
            layoutEstado.visibility = View.VISIBLE
            btnLoginDesdeTop.visibility = View.GONE
            txtEstadoRanking.text = "No se pudo cargar la clasificación en este momento."
            txtTotalJugadores.text = "0 cuentas"
            txtResumenMapa.text = "Sin conexión con Firebase"
        } else if (datos.isEmpty) {
            adaptadorRanking.notifyDataSetChanged()
            recyclerRanking.visibility = View.GONE
            layoutEstado.visibility = View.VISIBLE
            btnLoginDesdeTop.visibility = View.GONE
            txtEstadoRanking.text = "Todavía no hay jugadores registrados en el Top España."
            txtTotalJugadores.text = "0 cuentas"
            txtResumenMapa.text = "Aún no hay cuentas registradas para mostrar en el mapa"
        } else {
            for (documento in datos.documents) {
                val item: JugadorRanking = crearJugadorRanking(documento)
                if (item.tieneUbicacion) {
                    conUbicacion++
                }
                jugadores.add(item)
            }
            adaptadorRanking.notifyDataSetChanged()
            recyclerRanking.visibility = View.VISIBLE
            layoutEstado.visibility = View.GONE
            txtTotalJugadores.text = "${jugadores.size} cuentas"
            if (datos.metadata.isFromCache) {
                txtEstadoMapa.text = "● Caché local"
            } else {
                txtEstadoMapa.text = "● En vivo"
            }
            txtResumenMapa.text = "${jugadores.size} cuentas sincronizadas · $conUbicacion con ubicación en mapa"
        }
    }

    private fun crearJugadorRanking(documento: DocumentSnapshot): JugadorRanking {
        // Declaración
        val nombre: String
        val aura: Long
        val latitud: Double?
        val longitud: Double?
        val tieneUbicacion: Boolean

        // Inicialización
        nombre = documento.getString("nombre") ?: documento.id
        aura = documento.getLong("aura") ?: 0L
        latitud = documento.getDouble("latitud")
        longitud = documento.getDouble("longitud")
        tieneUbicacion = latitud != null && longitud != null

        // Ejecución
        return JugadorRanking(nombre, aura, tieneUbicacion)
    }

    private data class JugadorRanking(
        val nombre: String,
        val aura: Long,
        val tieneUbicacion: Boolean
    )

    private class AdaptadorRanking(
        private val lista: List<JugadorRanking>
    ) : RecyclerView.Adapter<AdaptadorRanking.RankingViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RankingViewHolder {
            val vista: View = LayoutInflater.from(parent.context).inflate(R.layout.item_ranking, parent, false)
            return RankingViewHolder(vista)
        }

        override fun onBindViewHolder(holder: RankingViewHolder, position: Int) {
            val item: JugadorRanking = lista[position]
            val puesto: Int = position + 1
            holder.txtPuesto.text = "#$puesto"
            holder.txtNombre.text = item.nombre
            holder.txtAura.text = "✨ ${item.aura}"
            if (item.tieneUbicacion) {
                holder.txtUbicacion.text = "📍 Última ubicación compartida"
            } else {
                holder.txtUbicacion.text = "📍 Ubicación pendiente"
            }
        }

        override fun getItemCount(): Int {
            return lista.size
        }

        class RankingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val txtPuesto: TextView = itemView.findViewById(R.id.txtPuestoRanking)
            val txtNombre: TextView = itemView.findViewById(R.id.txtNombreRanking)
            val txtUbicacion: TextView = itemView.findViewById(R.id.txtUbicacionRanking)
            val txtAura: TextView = itemView.findViewById(R.id.txtAuraRanking)
        }
    }
}
