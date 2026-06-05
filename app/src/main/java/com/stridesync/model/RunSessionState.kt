package com.stridesync.model

import kotlin.math.abs

enum class BeatMode { FIXED, ADAPTIVE }
enum class BeatStyle { SINGLE, DOUBLE, TRIPLET }
enum class SessionStatus { IDLE, RUNNING, PAUSED }

enum class PaceZone {
    ON_TARGET,
    SLIGHTLY_OFF,
    WAY_OFF
}

data class RunSessionState(
    val status: SessionStatus = SessionStatus.IDLE,
    val durationSeconds: Int = 0,
    val distanceMeters: Float = 0f,
    val currentSpeedMs: Float = 0f,
    val currentPaceSecPerKm: Float = 0f,
    val targetPaceSecPerKm: Float = 330f,
    val currentCadenceSpm: Float = 0f,
    val targetCadenceSpm: Float = 0f,
    val beatBpm: Float = 0f,
    val paceDeviationPct: Float = 0f,
    val gpsPoints: List<Pair<Double, Double>> = emptyList(),
    val completedSessionId: Long? = null,
    val tolerancePct: Float = 0.05f,
    val stepCount: Int = 0,
    val isGpsFallback: Boolean = false,
    val calibratedStrideLength: Float? = null
) {
    val paceZone: PaceZone
        get() = when {
            abs(paceDeviationPct) <= tolerancePct -> PaceZone.ON_TARGET
            abs(paceDeviationPct) <= tolerancePct * 2 -> PaceZone.SLIGHTLY_OFF
            else -> PaceZone.WAY_OFF
        }

    val isRunning: Boolean get() = status == SessionStatus.RUNNING
    val isPaused: Boolean get() = status == SessionStatus.PAUSED
    val isActive: Boolean get() = status == SessionStatus.RUNNING || status == SessionStatus.PAUSED
}

fun formatPace(paceSecPerKm: Float): String {
    if (paceSecPerKm <= 0f) return "--:--"
    val mins = (paceSecPerKm / 60).toInt()
    val secs = (paceSecPerKm % 60).toInt()
    return "%d:%02d".format(mins, secs)
}

fun formatDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatDistance(meters: Float): String {
    return if (meters >= 1000f) "%.2f km".format(meters / 1000f)
    else "%.0f m".format(meters)
}
