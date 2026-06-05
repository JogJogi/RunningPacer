package com.stridesync.engine

class KalmanFilter(private val processNoise: Float = 0.01f) {
    private var estimate = 0f
    private var errorCovariance = 1f

    fun update(measurement: Float, measurementNoise: Float): Float {
        val noise = measurementNoise.coerceAtLeast(0.001f)
        val gain = errorCovariance / (errorCovariance + noise)
        estimate += gain * (measurement - estimate)
        errorCovariance = (1f - gain) * errorCovariance + processNoise
        return estimate
    }

    fun reset() {
        estimate = 0f
        errorCovariance = 1f
    }
}
