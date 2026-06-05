package com.stridesync.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "run_sessions")
data class RunSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimestamp: Long,
    val durationSeconds: Int,
    val distanceMeters: Float,
    val avgPaceSecPerKm: Float,
    val avgCadenceSpm: Float,
    val targetPaceSecPerKm: Float,
    val paceDeviationPct: Float,
    val gpsPoints: String
)
