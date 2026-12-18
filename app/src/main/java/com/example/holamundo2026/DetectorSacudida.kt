package com.example.holamundo2026

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.sqrt

class DetectorSacudida(
    context: Context,
    private val receptor: Receptor,
    private val receptorMovimiento: ReceptorMovimiento? = null
) : SensorEventListener {
    interface Receptor {
        fun alSacudir(): Boolean
    }

    interface ReceptorMovimiento {
        fun alDetectarMovimiento(ahora: Long)
    }

    private val gestor = context.getSystemService(SensorManager::class.java)
    private val acelerometro = gestor?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var ultimoPico = 0L
    private var ultimoGiro = 0L
    private var sobreUmbral = false
    private var sobreUmbralContinuo = false

    fun iniciar(): Boolean {
        // Declaración
        val sensor: Sensor?

        // Inicialización
        sensor = acelerometro
        ultimoPico = 0L
        sobreUmbral = false
        sobreUmbralContinuo = false

        // Ejecución
        return sensor != null && gestor?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME) == true
    }

    fun detener() {
        gestor?.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(event: SensorEvent) {
        // Declaración
        val x: Float
        val y: Float
        val z: Float
        val fuerza: Float
        val ahora: Long

        // Inicialización
        x = event.values[0]
        y = event.values[1]
        z = event.values[2]
        fuerza = abs(sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH)
        ahora = SystemClock.elapsedRealtime()

        // Ejecución
        if (fuerza > 8.5f && !sobreUmbralContinuo) {
            sobreUmbralContinuo = true
            receptorMovimiento?.alDetectarMovimiento(ahora)
        } else if (fuerza < 4.5f) {
            sobreUmbralContinuo = false
        }

        if (fuerza > 12f && !sobreUmbral) {
            sobreUmbral = true
            if (ultimoPico != 0L && ahora - ultimoPico in 60L..450L && ahora - ultimoGiro > 1200L) {
                ultimoPico = 0L
                if (receptor.alSacudir()) {
                    ultimoGiro = ahora
                }
            } else {
                ultimoPico = ahora
            }
        } else if (fuerza < 6f) {
            sobreUmbral = false
        }
    }
}
