package com.stridesync.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.stridesync.model.BeatStyle
import kotlinx.coroutines.*
import kotlin.math.*

class BeatEngine(private val context: Context) {

    private val sampleRate = 44100
    private val beepHighHz = 880f
    private val beepLowHz  = 660f
    private val beepSec    = 0.05f

    private var audioTrack: AudioTrack? = null
    private var beatJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile var volumeEnabled = true
    @Volatile var hapticEnabled = true
    @Volatile var beatStyle = BeatStyle.SINGLE
    @Volatile private var currentBpm = 175f

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun generateBeep(freqHz: Float): ShortArray {
        val n = (sampleRate * beepSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = when {
                i < n * 0.1  -> i / (n * 0.1)
                i > n * 0.8  -> (n - i) / (n * 0.2)
                else         -> 1.0
            }
            (sin(2 * PI * freqHz * t) * env * Short.MAX_VALUE * 0.8).toInt().toShort()
        }
    }

    private fun createAudioTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 4)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun triggerHaptic(isAccent: Boolean) {
        if (!hapticEnabled) return
        val durationMs = if (isAccent) 60L else 30L
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun startBeat(bpm: Float) {
        stopBeat()
        currentBpm = bpm.coerceIn(50f, 300f)

        val highBeep = generateBeep(beepHighHz)
        val lowBeep  = generateBeep(beepLowHz)

        if (volumeEnabled) {
            audioTrack = createAudioTrack().also { it.play() }
        }

        beatJob = scope.launch {
            var beatIndex = 0
            while (isActive) {
                val intervalMs = (60_000f / currentBpm).toLong()
                val tickStart  = System.currentTimeMillis()

                val isAccent = when (beatStyle) {
                    BeatStyle.SINGLE  -> true
                    BeatStyle.DOUBLE  -> beatIndex % 2 == 0
                    BeatStyle.TRIPLET -> beatIndex % 3 == 0
                }
                val samples = if (isAccent) highBeep else lowBeep

                if (volumeEnabled) audioTrack?.write(samples, 0, samples.size)
                if (hapticEnabled) withContext(Dispatchers.Main) { triggerHaptic(isAccent) }

                beatIndex++
                val elapsed = System.currentTimeMillis() - tickStart
                val remaining = intervalMs - elapsed
                if (remaining > 2L) delay(remaining)
            }
        }
    }

    fun updateBpm(bpm: Float) {
        if (abs(bpm - currentBpm) > 0.5f) {
            startBeat(bpm)
        }
    }

    fun stopBeat() {
        beatJob?.cancel()
        beatJob = null
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.release()
        audioTrack = null
    }

    fun destroy() {
        stopBeat()
        scope.cancel()
    }
}
