package com.example.holamundo2026

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.holamundo2026.db.FBHelper
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.QuerySnapshot
import org.json.JSONArray
import org.json.JSONObject

class MapaJugadores(private val actividad: AppCompatActivity) : LocationListener {
    private val mapa: WebView = actividad.findViewById(R.id.webMapaJugadores)
    private val boton: Button = actividad.findViewById(R.id.btnActualizarUbicacion)
    private val estado: TextView = actividad.findViewById(R.id.txtResumenMapa)
    private val gestor = actividad.getSystemService(LocationManager::class.java)
    private val reloj = Handler(Looper.getMainLooper())
    private var puntos = JSONArray()
    private var preparado = false
    private var buscando = false
    private val tiempoAgotado = object : Runnable {
        override fun run() {
            detener()
            estado.text = "No se obtuvo una posición. Activa la ubicación e inténtalo otra vez."
        }
    }

    init {
        mapa.settings.javaScriptEnabled = true
        mapa.settings.allowFileAccess = false
        mapa.settings.allowContentAccess = false
        mapa.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? {
                // Declaración
                var respuesta: android.webkit.WebResourceResponse?

                // Inicialización
                respuesta = null

                // Ejecución
                if (request.url.toString() == "https://appassets.androidplatform.net/assets/mapa.html") {
                    respuesta = android.webkit.WebResourceResponse("text/html", "UTF-8", actividad.assets.open("mapa.html"))
                }
                return respuesta
            }
            override fun onPageFinished(view: WebView, url: String) {
                preparado = true
                dibujar()
            }
            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                return request.isForMainFrame
            }
        }
        mapa.loadUrl("https://appassets.androidplatform.net/assets/mapa.html")
        boton.setOnClickListener(object : View.OnClickListener {
            override fun onClick(view: View) {
                actualizarMiUbicacion()
            }
        })
    }

    fun mostrar(datos: QuerySnapshot?) {
        puntos = JSONArray()
        mapa.visibility = if (FirebaseAuth.getInstance().currentUser == null) View.GONE else View.VISIBLE
        boton.visibility = mapa.visibility
        if (datos != null && FirebaseAuth.getInstance().currentUser != null) {
            for (documento in datos.documents) {
                val latitud: Double? = documento.getDouble("latitud")
                val longitud: Double? = documento.getDouble("longitud")
                val punto: JSONObject = JSONObject()
                if (latitud != null && longitud != null && latitud in -90.0..90.0 && longitud in -180.0..180.0) {
                    punto.put("latitud", latitud)
                    punto.put("longitud", longitud)
                    punto.put("nombre", documento.getString("nombre") ?: "Jugador")
                    punto.put("aura", documento.getLong("aura") ?: 0)
                    punto.put("fecha", documento.getTimestamp("ubicacionActualizada")?.toDate()?.toString() ?: "")
                    puntos.put(punto)
                }
            }
        }
        dibujar()
    }

    private fun dibujar() {
        if (preparado) {
            mapa.evaluateJavascript("mostrarJugadores(" + puntos.toString() + ");", null)
        }
    }

    fun actualizarMiUbicacion() {
        if (FirebaseAuth.getInstance().currentUser != null) {
            if (ContextCompat.checkSelfPermission(actividad, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(actividad, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(actividad, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION), PERMISO_UBICACION)
            } else {
                buscar()
            }
        }
    }

    @Suppress("MissingPermission")
    private fun buscar() {
        detener()
        buscando = true
        estado.text = "Buscando tu ubicación…"
        boton.isEnabled = false
        try {
            for (proveedor in gestor.getProviders(true)) {
                if (proveedor == LocationManager.GPS_PROVIDER || proveedor == LocationManager.NETWORK_PROVIDER) {
                    gestor.requestLocationUpdates(proveedor, 1000L, 0f, this, Looper.getMainLooper())
                }
            }
            reloj.postDelayed(tiempoAgotado, 30000L)
        } catch (error: SecurityException) {
            detener()
            estado.text = "Se necesita permiso de ubicación."
        }
    }

    override fun onLocationChanged(location: Location) {
        // Declaración
        val uid: String?

        // Inicialización
        uid = FirebaseAuth.getInstance().currentUser?.uid

        // Ejecución
        if (buscando && uid != null) {
            detener()
            estado.text = "Guardando tu ubicación…"
            FBHelper().actualizarUbicacion(uid, location.latitude, location.longitude)
                .addOnCompleteListener(object : OnCompleteListener<Void> {
                    override fun onComplete(tarea: Task<Void>) {
                        estado.text = if (tarea.isSuccessful) "Ubicación compartida con el equipo." else "No se pudo guardar. Revisa tu conexión."
                    }
                })
        }
    }

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Compatibility callback")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

    fun detener() {
        buscando = false
        reloj.removeCallbacks(tiempoAgotado)
        gestor.removeUpdates(this)
        boton.isEnabled = true
    }

    fun cerrar() {
        detener()
        mapa.destroy()
    }

    companion object {
        const val PERMISO_UBICACION = 31
    }
}
