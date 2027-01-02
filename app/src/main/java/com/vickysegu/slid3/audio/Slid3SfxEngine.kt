package com.vickysegu.slid3.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class Slid3SfxEngine(context: Context) {
    private val appContext: Context = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val toneGen: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
    }.getOrNull()

    private val naviNotes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00)
    @Volatile
    private var lastTickTs = 0L
    @Volatile
    private var released = false

    private enum class Wave { TRIANGLE, SINE, SQUARE }

    private fun playBlip(
        startFreq: Double,
        endFreq: Double,
        durSec: Double,
        wave: Wave = Wave.TRIANGLE,
        gainPeak: Double = 0.22
    ) {
        if (released) return
        executor.execute {
            if (released) return@execute
            val sampleRate = 22050
            val count = (sampleRate * durSec).toInt().coerceAtLeast(1)
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count.toDouble()
                val freq = startFreq + (endFreq - startFreq) * t
                phase += 2.0 * PI * freq / sampleRate
                val raw = when (wave) {
                    Wave.SINE -> sin(phase)
                    Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7 else -0.7
                    Wave.TRIANGLE -> {
                        val norm = (phase / (2.0 * PI)) % 1.0
                        4.0 * abs(norm - 0.5) - 1.0
                    }
                }
                val env = if (t < 0.08) t / 0.08 else (1.0 - t)
                val sample = (raw * env * gainPeak * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }
            val played = runCatching {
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((durSec * 1000.0).toLong().coerceAtLeast(18L) + 12L)
                track.stop()
                track.release()
                true
            }.getOrDefault(false)
            if (!played) {
                runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 22) }
            }
        }
    }

    fun tick(enabled: Boolean, idx: Int = 0) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastTickTs < 55L) return
        lastTickTs = now
        val base = naviNotes[abs(idx) % naviNotes.size]
        playBlip(base, base * 1.18, 0.042, Wave.TRIANGLE, 0.18)
    }

    fun move(enabled: Boolean, idx: Int = 0) {
        if (!enabled) return
        val base = naviNotes[abs(idx) % naviNotes.size]
        playBlip(base, base * 1.24, 0.052, Wave.TRIANGLE, 0.20)
    }

    fun confirm(enabled: Boolean) {
        if (!enabled) return
        playBlip(587.33, 880.0, 0.065, Wave.TRIANGLE, 0.22)
    }

    fun back(enabled: Boolean) {
        if (!enabled) return
        playBlip(659.25, 392.0, 0.065, Wave.SINE, 0.20)
    }

    fun chime(enabled: Boolean) {
        if (!enabled) return
        playBlip(523.25, 1046.5, 0.095, Wave.SINE, 0.22)
    }

    fun notif(enabled: Boolean) {
        if (!enabled) return
        playBlip(783.99, 1174.66, 0.08, Wave.TRIANGLE, 0.20)
    }

    fun music(enabled: Boolean, action: String = "play") {
        if (!enabled) return
        when (action) {
            "prev" -> playBlip(659.25, 493.88, 0.055, Wave.TRIANGLE, 0.18)
            "next" -> playBlip(587.33, 783.99, 0.055, Wave.TRIANGLE, 0.18)
            else -> playBlip(523.25, 783.99, 0.065, Wave.SINE, 0.20)
        }
    }

    fun send(enabled: Boolean) {
        if (!enabled) return
        playBlip(659.25, 987.77, 0.075, Wave.SQUARE, 0.15)
    }

    fun haptic(ms: Long = 10L) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun release() {
        released = true
        runCatching { executor.shutdownNow() }
        runCatching { toneGen?.release() }
    }
}
