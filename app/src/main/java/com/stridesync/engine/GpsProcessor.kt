package com.stridesync.engine

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*

class GpsProcessor(
    private val context: Context,
    private val onUpdate: (speedMs: Float, distanceMeters: Float, lat: Double, lng: Double) -> Unit
) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val kalmanFilter = KalmanFilter(processNoise = 0.01f)
    private var totalDistance = 0f
    private var lastLocation: Location? = null
    private var isTracking = false

    var lastLocationMs: Long = 0L
        private set

    fun isGpsStale(thresholdMs: Long = 10_000L): Boolean =
        lastLocationMs > 0L && System.currentTimeMillis() - lastLocationMs > thresholdMs

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { processLocation(it) }
        }
    }

    @SuppressLint("MissingPermission")
    fun start(updateIntervalMs: Long = 1000L) {
        if (isTracking) return
        isTracking = true
        totalDistance = 0f
        lastLocation = null
        kalmanFilter.reset()

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, updateIntervalMs)
            .setMinUpdateIntervalMillis(updateIntervalMs / 2)
            .setMinUpdateDistanceMeters(1f)
            .build()

        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    fun stop() {
        isTracking = false
        fusedClient.removeLocationUpdates(locationCallback)
    }

    fun reset() {
        totalDistance = 0f
        lastLocation = null
        kalmanFilter.reset()
    }

    private fun processLocation(location: Location) {
        val rawSpeed = if (location.hasSpeed()) location.speed else 0f
        val measurementNoise = if (location.hasSpeedAccuracy()) {
            location.speedAccuracyMetersPerSecond
        } else {
            1f
        }
        val smoothedSpeed = kalmanFilter.update(rawSpeed, measurementNoise).coerceAtLeast(0f)

        lastLocation?.let { last ->
            val delta = location.distanceTo(last)
            if (delta < 200f) totalDistance += delta
        }
        lastLocation = location
        lastLocationMs = System.currentTimeMillis()

        onUpdate(smoothedSpeed, totalDistance, location.latitude, location.longitude)
    }
}
