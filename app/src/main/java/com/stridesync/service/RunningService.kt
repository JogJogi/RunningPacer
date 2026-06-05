package com.stridesync.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.stridesync.MainActivity
import com.stridesync.R
import com.stridesync.StrideSyncApplication
import com.stridesync.engine.BeatEngine
import com.stridesync.engine.CadenceCalculator
import com.stridesync.engine.GpsProcessor
import com.stridesync.data.db.RunSession
import com.stridesync.model.*
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs

class RunningService : Service() {

    companion object {
        const val ACTION_START  = "com.stridesync.START"
        const val ACTION_STOP   = "com.stridesync.STOP"
        const val ACTION_PAUSE  = "com.stridesync.PAUSE"
        const val ACTION_RESUME = "com.stridesync.RESUME"

        const val EXTRA_TARGET_PACE    = "target_pace"
        const val EXTRA_BEAT_MODE      = "beat_mode"
        const val EXTRA_BEAT_STYLE     = "beat_style"
        const val EXTRA_STRIDE_LENGTH  = "stride_length"
        const val EXTRA_VOLUME         = "volume_enabled"
        const val EXTRA_HAPTIC         = "haptic_enabled"
        const val EXTRA_SENSITIVITY    = "adaptive_sensitivity"
        const val EXTRA_TOLERANCE      = "tolerance_pct"
        const val EXTRA_VOICE_ALERTS   = "voice_alerts"
        const val EXTRA_GPS_RATE       = "gps_rate"

        const val NOTIFICATION_ID  = 1001
        const val CHANNEL_ID       = "running_service"
    }

    private val repo by lazy { (application as StrideSyncApplication).repository }
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private lateinit var beatEngine: BeatEngine
    private lateinit var gpsProcessor: GpsProcessor
    private lateinit var cadenceCalculator: CadenceCalculator

    private var timerJob: Job? = null
    private var sessionStartMs = 0L
    private var pausedSecs = 0
    private var lastPauseMs = 0L

    private var targetBeatMode   = BeatMode.FIXED
    private var targetCadence    = 175f
    private var targetSpeedMs    = 0f
    private var sensitivity      = 0.3f
    private var voiceAlerts      = false
    private var gpsPoints        = mutableListOf<Pair<Double, Double>>()
    private var paceReadings     = mutableListOf<Float>()
    private var tts: TextToSpeech? = null
    private var lastAlertTime    = 0L

    override fun onCreate() {
        super.onCreate()
        beatEngine        = BeatEngine(this)
        gpsProcessor      = GpsProcessor(this, ::handleGpsUpdate)
        cadenceCalculator = CadenceCalculator(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START  -> handleStart(intent)
            ACTION_STOP   -> handleStop()
            ACTION_PAUSE  -> handlePause()
            ACTION_RESUME -> handleResume()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ── Start ────────────────────────────────────────────────────────────────

    private fun handleStart(intent: Intent) {
        val targetPace  = intent.getFloatExtra(EXTRA_TARGET_PACE, 330f)
        val beatModeStr = intent.getStringExtra(EXTRA_BEAT_MODE) ?: "FIXED"
        val beatStyleStr= intent.getStringExtra(EXTRA_BEAT_STYLE) ?: "SINGLE"
        val strideLen   = intent.getFloatExtra(EXTRA_STRIDE_LENGTH, 0.95f)
        val volEnabled  = intent.getBooleanExtra(EXTRA_VOLUME, true)
        val hapEnabled  = intent.getBooleanExtra(EXTRA_HAPTIC, true)
        sensitivity     = intent.getFloatExtra(EXTRA_SENSITIVITY, 0.3f)
        val tolerance   = intent.getFloatExtra(EXTRA_TOLERANCE, 0.05f)
        voiceAlerts     = intent.getBooleanExtra(EXTRA_VOICE_ALERTS, false)
        val gpsRate     = intent.getLongExtra(EXTRA_GPS_RATE, 1000L)

        targetBeatMode  = runCatching { BeatMode.valueOf(beatModeStr) }.getOrDefault(BeatMode.FIXED)
        val beatStyle   = runCatching { com.stridesync.model.BeatStyle.valueOf(beatStyleStr) }.getOrDefault(com.stridesync.model.BeatStyle.SINGLE)

        targetCadence   = CadenceCalculator.targetCadence(targetPace, strideLen)
        targetSpeedMs   = 1000f / targetPace

        sessionStartMs  = System.currentTimeMillis()
        pausedSecs      = 0
        gpsPoints.clear()
        paceReadings.clear()

        setupForeground()

        beatEngine.apply {
            volumeEnabled = volEnabled
            hapticEnabled = hapEnabled
            this.beatStyle= beatStyle
        }

        repo.updateState {
            RunSessionState(
                status             = SessionStatus.RUNNING,
                targetPaceSecPerKm = targetPace,
                targetCadenceSpm   = targetCadence,
                beatBpm            = targetCadence,
                tolerancePct       = tolerance
            )
        }

        beatEngine.startBeat(targetCadence)
        gpsProcessor.start(gpsRate)
        cadenceCalculator.start { cad ->
            repo.updateState { it.copy(currentCadenceSpm = cad, stepCount = cadenceCalculator.totalSteps) }
        }

        if (voiceAlerts) initTts()

        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val elapsed = ((System.currentTimeMillis() - sessionStartMs) / 1000).toInt() - pausedSecs
                repo.updateState { it.copy(durationSeconds = elapsed) }

                val state = repo.sessionState.value
                if (targetBeatMode == BeatMode.ADAPTIVE && state.currentSpeedMs > 0.3f) {
                    val newBpm = CadenceCalculator.adaptiveBpm(
                        targetCadence, targetSpeedMs, state.currentSpeedMs, sensitivity
                    )
                    beatEngine.updateBpm(newBpm)
                    repo.updateState { it.copy(beatBpm = newBpm) }
                }

                checkVoiceAlert(state)
                updateNotification(state)
            }
        }
    }

    // ── GPS update ───────────────────────────────────────────────────────────

    private fun handleGpsUpdate(speedMs: Float, distanceM: Float, lat: Double, lng: Double) {
        gpsPoints.add(lat to lng)
        val paceSecPerKm = if (speedMs > 0.3f) 1000f / speedMs else 0f
        if (paceSecPerKm > 0f) paceReadings.add(paceSecPerKm)

        val target = repo.sessionState.value.targetPaceSecPerKm
        val dev = if (target > 0f && paceSecPerKm > 0f) (paceSecPerKm - target) / target else 0f

        repo.updateState {
            it.copy(
                currentSpeedMs     = speedMs,
                currentPaceSecPerKm= paceSecPerKm,
                distanceMeters     = distanceM,
                paceDeviationPct   = dev,
                gpsPoints          = gpsPoints.toList()
            )
        }
    }

    // ── Pause / Resume / Stop ────────────────────────────────────────────────

    private fun handlePause() {
        lastPauseMs = System.currentTimeMillis()
        timerJob?.cancel()
        beatEngine.stopBeat()
        gpsProcessor.stop()
        repo.updateState { it.copy(status = SessionStatus.PAUSED) }
    }

    private fun handleResume() {
        pausedSecs += ((System.currentTimeMillis() - lastPauseMs) / 1000).toInt()
        val bpm = repo.sessionState.value.beatBpm
        beatEngine.startBeat(bpm)
        gpsProcessor.start()
        repo.updateState { it.copy(status = SessionStatus.RUNNING) }
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val elapsed = ((System.currentTimeMillis() - sessionStartMs) / 1000).toInt() - pausedSecs
                repo.updateState { it.copy(durationSeconds = elapsed) }
                val state = repo.sessionState.value
                if (targetBeatMode == BeatMode.ADAPTIVE && state.currentSpeedMs > 0.3f) {
                    val newBpm = CadenceCalculator.adaptiveBpm(targetCadence, targetSpeedMs, state.currentSpeedMs, sensitivity)
                    beatEngine.updateBpm(newBpm)
                    repo.updateState { it.copy(beatBpm = newBpm) }
                }
                updateNotification(state)
            }
        }
    }

    private fun handleStop() {
        timerJob?.cancel()
        beatEngine.stopBeat()
        gpsProcessor.stop()
        cadenceCalculator.stop()
        tts?.shutdown()

        val state = repo.sessionState.value
        scope.launch {
            val avgPace = if (paceReadings.isNotEmpty()) paceReadings.average().toFloat() else state.targetPaceSecPerKm
            val avgCad  = state.currentCadenceSpm
            val dev     = if (avgPace > 0f && state.targetPaceSecPerKm > 0f)
                abs((avgPace - state.targetPaceSecPerKm) / state.targetPaceSecPerKm) else 0f

            val pointsJson = Json.encodeToString(gpsPoints.map { listOf(it.first, it.second) })
            val session = RunSession(
                startTimestamp     = sessionStartMs,
                durationSeconds    = state.durationSeconds,
                distanceMeters     = state.distanceMeters,
                avgPaceSecPerKm    = avgPace,
                avgCadenceSpm      = avgCad,
                targetPaceSecPerKm = state.targetPaceSecPerKm,
                paceDeviationPct   = dev,
                gpsPoints          = pointsJson
            )
            val savedId = repo.saveSession(session)
            repo.updateState { it.copy(status = SessionStatus.IDLE, completedSessionId = savedId) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    // ── Voice alerts ─────────────────────────────────────────────────────────

    private fun checkVoiceAlert(state: RunSessionState) {
        if (!voiceAlerts || tts == null) return
        val now = System.currentTimeMillis()
        if (now - lastAlertTime < 15_000L) return
        if (state.paceZone == PaceZone.WAY_OFF) {
            val msg = if (state.paceDeviationPct > 0) "Too slow, speed up" else "Too fast, slow down"
            tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "alert")
            lastAlertTime = now
        }
    }

    private fun initTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.ENGLISH
        }
    }

    // ── Notification ──────────────────────────────────────────────────────────

    private fun setupForeground() {
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Warming up…"))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Running Session", NotificationManager.IMPORTANCE_LOW)
            ch.description = "Shows run stats while StrideSync is active"
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String = ""): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("StrideSync Active")
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(state: RunSessionState) {
        val text = "Pace ${formatPace(state.currentPaceSecPerKm)}  ·  ${formatDistance(state.distanceMeters)}"
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        beatEngine.destroy()
        scope.cancel()
    }
}
