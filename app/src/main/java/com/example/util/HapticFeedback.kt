package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Apple-Style Taptic + Multi-Harmonic Acoustic & Luxury Gym Sound Synthesizer.
 * Synthesizes clean PCM waveforms with harmonic overtones, smooth ADSR envelopes,
 * and coordinated Android VibrationEffects for tactile menus, transitions, weight plates,
 * rest timers, and set/workout completions.
 */
object HapticFeedback {
    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private const val SAMPLE_RATE = 24000

    /** Crisp Apple glass micro-tap for buttons & cards */
    fun tap(context: Context? = null) {
        vibratePulse(context, 12L, 68)
        playSequence(
            listOf(
                ToneSpec(freqHz = 420.0, overtoneHz = 840.0, durationMs = 24, volume = 0.16, decay = 7.5)
            )
        )
    }

    /** Silky magnetic detent snap for Floating Bottom Bar & Segmented Controls */
    fun tabSwitch(context: Context? = null) {
        vibratePulse(context, 15L, 90)
        playSequence(
            listOf(
                ToneSpec(freqHz = 290.0, overtoneHz = 580.0, durationMs = 26, volume = 0.17, decay = 6.0),
                ToneSpec(freqHz = 520.0, overtoneHz = 1040.0, durationMs = 36, volume = 0.15, decay = 5.5)
            )
        )
    }

    /** Subtle airy upward shimmer when pushing/transitioning between screens */
    fun navigate(context: Context? = null) {
        vibratePulse(context, 10L, 52)
        playSequence(
            listOf(
                ToneSpec(freqHz = 360.0, overtoneHz = 720.0, durationMs = 30, volume = 0.11, decay = 5.5),
                ToneSpec(freqHz = 540.0, overtoneHz = 1080.0, durationMs = 45, volume = 0.12, decay = 5.0)
            )
        )
    }

    /** Authentic luxury iron weight-plate clink when adjusting kg (+kg sharper, -kg deeper) */
    fun weightPlateTick(context: Context? = null, isUp: Boolean = true) {
        vibratePulse(context, if (isUp) 18L else 22L, if (isUp) 115 else 130)
        val base = if (isUp) 680.0 else 470.0
        val metallic = if (isUp) 1640.0 else 1120.0
        playSequence(
            listOf(
                ToneSpec(freqHz = base, overtoneHz = metallic, durationMs = 34, volume = 0.20, decay = 9.0)
            )
        )
    }

    /** Satisfying Apple Fitness+ double-harmonic chime on completing a workout set */
    fun setComplete(context: Context? = null) {
        vibratePattern(context, longArrayOf(0, 18, 28, 30), intArrayOf(0, 130, 0, 185))
        playSequence(
            listOf(
                ToneSpec(freqHz = 523.25, overtoneHz = 1046.5, durationMs = 68, volume = 0.24, decay = 4.2),
                ToneSpec(freqHz = 659.25, overtoneHz = 1318.5, durationMs = 115, volume = 0.26, decay = 3.5)
            )
        )
    }

    /** Crisp studio stopwatch tick for the final 3 seconds of rest countdown */
    fun restCountdownTick(context: Context? = null) {
        vibratePulse(context, 10L, 80)
        playSequence(
            listOf(
                ToneSpec(freqHz = 880.0, overtoneHz = 1760.0, durationMs = 28, volume = 0.18, decay = 8.5)
            )
        )
    }

    /** Energetic gym ring-closure chime when rest timer finishes */
    fun restComplete(context: Context? = null) {
        vibratePattern(context, longArrayOf(0, 26, 40, 42), intArrayOf(0, 160, 0, 220))
        playSequence(
            listOf(
                ToneSpec(freqHz = 587.33, overtoneHz = 1174.66, durationMs = 65, volume = 0.24, decay = 4.0),
                ToneSpec(freqHz = 783.99, overtoneHz = 1567.98, durationMs = 75, volume = 0.26, decay = 3.8),
                ToneSpec(freqHz = 1046.50, overtoneHz = 2093.0, durationMs = 130, volume = 0.27, decay = 3.2)
            )
        )
    }

    /** Triumphant Liquid Gold shimmer arpeggio when finishing a full training session */
    fun workoutComplete(context: Context? = null) {
        vibratePattern(context, longArrayOf(0, 25, 35, 35, 45, 55), intArrayOf(0, 140, 0, 180, 0, 240))
        playSequence(
            listOf(
                ToneSpec(freqHz = 440.0, overtoneHz = 880.0, durationMs = 75, volume = 0.24, decay = 3.6),
                ToneSpec(freqHz = 554.37, overtoneHz = 1108.73, durationMs = 80, volume = 0.26, decay = 3.4),
                ToneSpec(freqHz = 659.25, overtoneHz = 1318.51, durationMs = 95, volume = 0.28, decay = 3.2),
                ToneSpec(freqHz = 880.0, overtoneHz = 1760.0, durationMs = 190, volume = 0.30, decay = 2.6)
            )
        )
    }

    /** Subtle luxury obsidian + champagne bell chime when splash screen finishes loading */
    fun splashChime(context: Context? = null) {
        vibratePulse(context, 16L, 75)
        playSequence(
            listOf(
                ToneSpec(freqHz = 329.63, overtoneHz = 659.25, durationMs = 95, volume = 0.16, decay = 3.0),
                ToneSpec(freqHz = 493.88, overtoneHz = 987.77, durationMs = 140, volume = 0.18, decay = 2.8)
            )
        )
    }

    /** Progressive Borg RPE intensity selector tone & vibration ramp */
    fun rpeSelect(context: Context? = null, level: Int) {
        val clamped = level.coerceIn(1, 10)
        val freq = 240.0 + (clamped - 1) * 42.0
        vibratePulse(context, (12L + clamped * 2L), (65 + clamped * 16).coerceAtMost(245))
        playSequence(
            listOf(
                ToneSpec(freqHz = freq, overtoneHz = freq * 2.0, durationMs = 46, volume = 0.22, decay = 5.2)
            )
        )
    }

    private data class ToneSpec(
        val freqHz: Double,
        val overtoneHz: Double = 0.0,
        val durationMs: Int,
        val volume: Double,
        val decay: Double = 4.0
    )

    private fun getVibrator(context: Context?): Vibrator? {
        if (context == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun vibratePulse(context: Context?, durationMs: Long, amplitude: Int) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Gracefully ignore when device/emulator lacks vibrator hardware
        }
    }

    private fun vibratePattern(context: Context?, timings: LongArray, amplitudes: IntArray) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Throwable) {
            // Safe no-op
        }
    }

    private fun playSequence(tones: List<ToneSpec>) {
        audioScope.launch {
            try {
                val totalSamples = tones.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var offset = 0
                tones.forEach { tone ->
                    val count = (SAMPLE_RATE * tone.durationMs) / 1000
                    val attackSamples = (SAMPLE_RATE * 0.004).toInt().coerceAtLeast(1)
                    val releaseSamples = (count / 5).coerceAtLeast(1)
                    for (i in 0 until count) {
                        val tNorm = i.toDouble() / count.toDouble()
                        val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                        val tailFade = if (i > count - releaseSamples) {
                            (count - i).toDouble() / releaseSamples
                        } else {
                            1.0
                        }
                        val expDecay = exp(-tone.decay * tNorm)
                        val env = attack * tailFade * (0.28 + 0.72 * expDecay)

                        val fundamental = sin(2.0 * PI * tone.freqHz * i / SAMPLE_RATE)
                        val harmonic = if (tone.overtoneHz > 0.0) {
                            0.30 * sin(2.0 * PI * tone.overtoneHz * i / SAMPLE_RATE) * exp(-tone.decay * 1.4 * tNorm)
                        } else {
                            0.0
                        }
                        val shimmer = 0.09 * sin(2.0 * PI * (tone.freqHz * 3.0) * i / SAMPLE_RATE) * exp(-tone.decay * 2.2 * tNorm)

                        val sample = (fundamental + harmonic + shimmer) * tone.volume * env
                        pcm[offset + i] = (sample * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    offset += count
                }

                val bufferBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = tones.sumOf { it.durationMs }.toLong() + 45L
                delay(sleepMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Safe no-op if audio hardware is unavailable
            }
        }
    }
}
