package com.stridesync.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stridesync.StrideSyncApplication
import com.stridesync.data.preferences.UserPrefs
import com.stridesync.model.BeatMode
import com.stridesync.model.BeatStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = (app as StrideSyncApplication).userPreferences

    val userPrefs: StateFlow<UserPrefs> = prefs.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPrefs()
    )

    fun setTargetPace(paceSecPerKm: Float) = viewModelScope.launch {
        prefs.updateTargetPace(paceSecPerKm)
    }

    fun setBeatMode(mode: BeatMode) = viewModelScope.launch {
        prefs.updateBeatMode(mode)
    }

    fun setBeatStyle(style: BeatStyle) = viewModelScope.launch {
        prefs.updateBeatStyle(style)
    }

    fun setStrideLength(m: Float) = viewModelScope.launch {
        prefs.updateStrideLength(m)
    }

    fun setVolumeEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateVolumeEnabled(enabled)
    }

    fun setHapticEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateHapticEnabled(enabled)
    }

    fun setAdaptiveSensitivity(v: Float) = viewModelScope.launch {
        prefs.updateAdaptiveSensitivity(v)
    }

    fun setTolerancePct(pct: Float) = viewModelScope.launch {
        prefs.updateTolerancePct(pct)
    }

    fun setVoiceAlerts(enabled: Boolean) = viewModelScope.launch {
        prefs.updateVoiceAlerts(enabled)
    }

    fun setGpsUpdateRate(rateMs: Long) = viewModelScope.launch {
        prefs.updateGpsUpdateRate(rateMs)
    }

    fun setDarkMode(dark: Boolean) = viewModelScope.launch {
        prefs.updateDarkMode(dark)
    }
}
