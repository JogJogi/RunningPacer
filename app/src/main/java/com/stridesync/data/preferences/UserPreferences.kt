package com.stridesync.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.stridesync.model.BeatMode
import com.stridesync.model.BeatStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserPrefs(
    val targetPaceSecPerKm: Float = 330f,
    val beatMode: BeatMode = BeatMode.FIXED,
    val beatStyle: BeatStyle = BeatStyle.SINGLE,
    val strideLengthM: Float = 0.95f,
    val volumeEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val adaptiveSensitivity: Float = 0.3f,
    val tolerancePct: Float = 0.05f,
    val voiceAlertsEnabled: Boolean = false,
    val gpsUpdateRateMs: Long = 1000L,
    val isDarkMode: Boolean = false
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val TARGET_PACE = floatPreferencesKey("target_pace")
        val BEAT_MODE = stringPreferencesKey("beat_mode")
        val BEAT_STYLE = stringPreferencesKey("beat_style")
        val STRIDE_LENGTH = floatPreferencesKey("stride_length")
        val VOLUME_ENABLED = booleanPreferencesKey("volume_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val ADAPTIVE_SENSITIVITY = floatPreferencesKey("adaptive_sensitivity")
        val TOLERANCE_PCT = floatPreferencesKey("tolerance_pct")
        val VOICE_ALERTS = booleanPreferencesKey("voice_alerts")
        val GPS_UPDATE_RATE = longPreferencesKey("gps_update_rate")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            targetPaceSecPerKm = prefs[Keys.TARGET_PACE] ?: 330f,
            beatMode = prefs[Keys.BEAT_MODE]?.let { runCatching { BeatMode.valueOf(it) }.getOrNull() } ?: BeatMode.FIXED,
            beatStyle = prefs[Keys.BEAT_STYLE]?.let { runCatching { BeatStyle.valueOf(it) }.getOrNull() } ?: BeatStyle.SINGLE,
            strideLengthM = prefs[Keys.STRIDE_LENGTH] ?: 0.95f,
            volumeEnabled = prefs[Keys.VOLUME_ENABLED] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            adaptiveSensitivity = prefs[Keys.ADAPTIVE_SENSITIVITY] ?: 0.3f,
            tolerancePct = prefs[Keys.TOLERANCE_PCT] ?: 0.05f,
            voiceAlertsEnabled = prefs[Keys.VOICE_ALERTS] ?: false,
            gpsUpdateRateMs = prefs[Keys.GPS_UPDATE_RATE] ?: 1000L,
            isDarkMode = prefs[Keys.DARK_MODE] ?: false
        )
    }

    suspend fun updateTargetPace(paceSecPerKm: Float) =
        context.dataStore.edit { it[Keys.TARGET_PACE] = paceSecPerKm }

    suspend fun updateBeatMode(mode: BeatMode) =
        context.dataStore.edit { it[Keys.BEAT_MODE] = mode.name }

    suspend fun updateBeatStyle(style: BeatStyle) =
        context.dataStore.edit { it[Keys.BEAT_STYLE] = style.name }

    suspend fun updateStrideLength(length: Float) =
        context.dataStore.edit { it[Keys.STRIDE_LENGTH] = length }

    suspend fun updateVolumeEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.VOLUME_ENABLED] = enabled }

    suspend fun updateHapticEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }

    suspend fun updateAdaptiveSensitivity(v: Float) =
        context.dataStore.edit { it[Keys.ADAPTIVE_SENSITIVITY] = v }

    suspend fun updateTolerancePct(pct: Float) =
        context.dataStore.edit { it[Keys.TOLERANCE_PCT] = pct }

    suspend fun updateVoiceAlerts(enabled: Boolean) =
        context.dataStore.edit { it[Keys.VOICE_ALERTS] = enabled }

    suspend fun updateGpsUpdateRate(rateMs: Long) =
        context.dataStore.edit { it[Keys.GPS_UPDATE_RATE] = rateMs }

    suspend fun updateDarkMode(dark: Boolean) =
        context.dataStore.edit { it[Keys.DARK_MODE] = dark }
}
