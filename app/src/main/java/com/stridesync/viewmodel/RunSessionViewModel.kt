package com.stridesync.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stridesync.StrideSyncApplication
import com.stridesync.data.db.RunSession
import com.stridesync.data.preferences.UserPrefs
import com.stridesync.model.RunSessionState
import com.stridesync.service.RunningService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RunSessionViewModel(app: Application) : AndroidViewModel(app) {

    private val repo  = (app as StrideSyncApplication).repository
    private val prefs = app.userPreferences

    val sessionState: StateFlow<RunSessionState> = repo.sessionState

    val userPrefs: StateFlow<UserPrefs> = prefs.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPrefs()
    )

    val recentSessions: StateFlow<List<RunSession>> = repo.getRecentSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun startRun(p: UserPrefs) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, RunningService::class.java).apply {
            action = RunningService.ACTION_START
            putExtra(RunningService.EXTRA_TARGET_PACE,   p.targetPaceSecPerKm)
            putExtra(RunningService.EXTRA_BEAT_MODE,     p.beatMode.name)
            putExtra(RunningService.EXTRA_BEAT_STYLE,    p.beatStyle.name)
            putExtra(RunningService.EXTRA_STRIDE_LENGTH, p.strideLengthM)
            putExtra(RunningService.EXTRA_VOLUME,        p.volumeEnabled)
            putExtra(RunningService.EXTRA_HAPTIC,        p.hapticEnabled)
            putExtra(RunningService.EXTRA_SENSITIVITY,   p.adaptiveSensitivity)
            putExtra(RunningService.EXTRA_TOLERANCE,     p.tolerancePct)
            putExtra(RunningService.EXTRA_VOICE_ALERTS,  p.voiceAlertsEnabled)
            putExtra(RunningService.EXTRA_GPS_RATE,      p.gpsUpdateRateMs)
        }
        ctx.startForegroundService(intent)
    }

    fun pauseRun() = sendAction(RunningService.ACTION_PAUSE)

    fun resumeRun() = sendAction(RunningService.ACTION_RESUME)

    fun stopRun() = sendAction(RunningService.ACTION_STOP)

    fun clearCompletedSession() {
        repo.updateState { it.copy(completedSessionId = null) }
    }

    suspend fun getSession(id: Long): RunSession? = repo.getSessionById(id)

    private fun sendAction(action: String) {
        val ctx = getApplication<Application>()
        ctx.startService(Intent(ctx, RunningService::class.java).apply { this.action = action })
    }
}

private val Application.userPreferences
    get() = (this as StrideSyncApplication).userPreferences
