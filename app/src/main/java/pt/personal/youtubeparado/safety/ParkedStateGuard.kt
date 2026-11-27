package pt.personal.youtubeparado.safety

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.car.app.CarContext
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.CarHardwareLocation
import androidx.car.app.hardware.info.CarSensors
import androidx.car.app.hardware.info.Speed
import androidx.core.content.ContextCompat
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Bloqueia vídeo quando o veículo está em movimento.
 *
 * Sinais:
 * 1. Velocidade CAN/GNSS do carro ([Speed] via Car App Library), quando exposta pelo SEAT/AA.
 * 2. Localização do hardware do carro (GNSS do veículo), se disponível.
 * 3. Velocidade GPS do telemóvel (reserva; menos fiável em parques/garagens).
 *
 * Sem qualquer leitura válida: bloqueia vídeo (postura conservadora).
 */
class ParkedStateGuard(
    private val carContext: CarContext,
    private val phoneContext: Context,
) : LocationListener {

    interface Listener {
        fun onParkedChanged(isParked: Boolean)
    }

    private val listeners = CopyOnWriteArraySet<Listener>()
    private val handler = Handler(Looper.getMainLooper())
    private val mainExecutor = carContext.mainExecutor

    private var carSpeedMps: Float? = null
    private var phoneGpsSpeedMps: Float? = null
    private var started = false

    private val speedListener =
        object : OnCarDataAvailableListener<Speed> {
            override fun onCarDataAvailable(data: Speed) {
                val raw = data.rawSpeedMetersPerSecond
                if (raw.status == CarValue.STATUS_SUCCESS && raw.value != null) {
                    carSpeedMps = raw.value
                    notifyIfChanged()
                }
            }
        }

    private val carLocationListener =
        object : OnCarDataAvailableListener<CarHardwareLocation> {
            override fun onCarDataAvailable(data: CarHardwareLocation) {
                val locValue = data.location
                if (locValue.status != CarValue.STATUS_SUCCESS) return
                val location = locValue.value ?: return
                if (location.hasSpeed()) {
                    carSpeedMps = location.speed
                    notifyIfChanged()
                }
            }
        }

    private val locationManager: LocationManager? =
        phoneContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun addListener(listener: Listener) {
        listeners.add(listener)
        listener.onParkedChanged(isParked())
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun start() {
        if (started) return
        started = true

        try {
            val hardware = carContext.getCarService(CarHardwareManager::class.java)
            hardware.carInfo.addSpeedListener(mainExecutor, speedListener)
        } catch (_: Exception) {
            // Head unit / DHU sem velocidade
        }

        try {
            val hardware = carContext.getCarService(CarHardwareManager::class.java)
            hardware.carSensors.addCarHardwareLocationListener(
                CarSensors.UPDATE_RATE_NORMAL,
                mainExecutor,
                carLocationListener,
            )
        } catch (_: Exception) {
        }

        startPhoneGpsIfAllowed()
    }

    fun stop() {
        if (!started) return
        started = false
        try {
            val hardware = carContext.getCarService(CarHardwareManager::class.java)
            hardware.carInfo.removeSpeedListener(speedListener)
            hardware.carSensors.removeCarHardwareLocationListener(carLocationListener)
        } catch (_: Exception) {
        }
        try {
            locationManager?.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    fun isParked(): Boolean {
        val carSpeed = carSpeedMps
        if (carSpeed != null) {
            return carSpeed < MOVING_THRESHOLD_MPS
        }

        val gpsSpeed = phoneGpsSpeedMps
        if (gpsSpeed != null) {
            return gpsSpeed < MOVING_THRESHOLD_MPS
        }

        return false
    }

    fun statusLabel(): String {
        return when {
            carSpeedMps != null -> "Velocidade carro: ${"%.1f".format((carSpeedMps ?: 0f) * 3.6f)} km/h"
            phoneGpsSpeedMps != null -> "GPS telemóvel: ${"%.1f".format((phoneGpsSpeedMps ?: 0f) * 3.6f)} km/h"
            else -> "Sem sinal de velocidade — vídeo bloqueado"
        }
    }

    private fun startPhoneGpsIfAllowed() {
        val fine =
            ContextCompat.checkSelfPermission(
                phoneContext,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        val coarse =
            ContextCompat.checkSelfPermission(
                phoneContext,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return
        val manager = locationManager ?: return
        try {
            val provider =
                when {
                    manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                        LocationManager.GPS_PROVIDER
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                        LocationManager.NETWORK_PROVIDER
                    else -> return
                }
            manager.requestLocationUpdates(provider, 1500L, 1f, this, Looper.getMainLooper())
            manager.getLastKnownLocation(provider)?.let { onLocationChanged(it) }
        } catch (_: SecurityException) {
        }
    }

    override fun onLocationChanged(location: Location) {
        if (location.hasSpeed()) {
            phoneGpsSpeedMps = location.speed
            notifyIfChanged()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    private var lastParked: Boolean? = null

    private fun notifyIfChanged() {
        val parked = isParked()
        if (lastParked == parked) return
        lastParked = parked
        handler.post {
            listeners.forEach { it.onParkedChanged(parked) }
        }
    }

    companion object {
        /** ~3.6 km/h — abaixo disto consideramos parado. */
        private const val MOVING_THRESHOLD_MPS = 1.0f
    }
}