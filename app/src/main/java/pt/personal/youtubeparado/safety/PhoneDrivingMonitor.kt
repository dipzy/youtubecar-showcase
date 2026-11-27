package pt.personal.youtubeparado.safety

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import pt.personal.youtubeparado.domain.model.DrivingMode
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.domain.policy.DrivingPolicy

/**
 * Atualiza [DrivingMode] no telemóvel quando não há sessão Android Auto ativa (GPS).
 */
@Singleton
class PhoneDrivingMonitor
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val coordinator: PlaybackCoordinator,
) : LocationListener {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var started = false
    private var lastSpeed: Float? = null

    fun start() {
        if (started) return
        if (!hasLocationPermission()) return
        started = true
        try {
            val provider =
                when {
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                        LocationManager.GPS_PROVIDER
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                        LocationManager.NETWORK_PROVIDER
                    else -> return
                }
            locationManager.requestLocationUpdates(provider, 2000L, 1f, this, Looper.getMainLooper())
            locationManager.getLastKnownLocation(provider)?.let { onLocationChanged(it) }
        } catch (_: SecurityException) {
        }
    }

    fun stop() {
        if (!started) return
        started = false
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    override fun onLocationChanged(location: Location) {
        if (!location.hasSpeed()) return
        lastSpeed = location.speed
        applyIfPhoneOnly()
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit

    private fun applyIfPhoneOnly() {
        if (coordinator.state.value.carSessionActive) return
        coordinator.setDrivingMode(DrivingPolicy.fromSpeedMps(lastSpeed))
    }

    private fun hasLocationPermission(): Boolean {
        val fine =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val coarse =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }
}