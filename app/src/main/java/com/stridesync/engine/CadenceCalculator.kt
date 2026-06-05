package com.stridesync.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class CadenceCalculator(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val stepWindowMs = 6000L
    private val recentStepTimes = ArrayDeque<Long>()

    var currentCadenceSpm: Float = 0f
        private set
    var totalSteps: Int = 0
        private set

    private var onUpdate: ((cadenceSpm: Float) -> Unit)? = null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type != Sensor.TYPE_STEP_DETECTOR) return
            val now = System.currentTimeMillis()
            recentStepTimes.addLast(now)
            totalSteps++
            recentStepTimes.removeAll { it < now - stepWindowMs }
            currentCadenceSpm = recentStepTimes.size * (60_000f / stepWindowMs)
            onUpdate?.invoke(currentCadenceSpm)
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
    }

    fun start(onCadenceUpdate: (Float) -> Unit) {
        onUpdate = onCadenceUpdate
        stepSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_FASTEST)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(listener)
        onUpdate = null
    }

    fun reset() {
        recentStepTimes.clear()
        totalSteps = 0
        currentCadenceSpm = 0f
    }

    companion object {
        fun targetCadence(targetPaceSecPerKm: Float, strideLengthM: Float): Float {
            if (targetPaceSecPerKm <= 0f || strideLengthM <= 0f) return 0f
            val speedMs = 1000f / targetPaceSecPerKm
            return speedMs * 60f / strideLengthM
        }

        fun adaptiveBpm(
            targetCadence: Float,
            targetSpeedMs: Float,
            currentSpeedMs: Float,
            sensitivity: Float = 0.3f
        ): Float {
            if (targetSpeedMs <= 0f || targetCadence <= 0f) return targetCadence
            val deltaV = targetSpeedMs - currentSpeedMs
            val raw = targetCadence * (1f + sensitivity * deltaV / targetSpeedMs)
            return raw.coerceIn(targetCadence * 0.8f, targetCadence * 1.2f)
        }
    }
}
