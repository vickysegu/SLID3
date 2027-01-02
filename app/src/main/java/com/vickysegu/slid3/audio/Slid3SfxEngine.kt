package com.vickysegu.slid3.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class Slid3SfxEngine(private val context: Context) {
    private val toneGen: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
    }.getOrNull()

    fun tick(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 22) }
    }

    fun confirm(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 38) }
    }

    fun back(enabled: Boolean) {
        if (!enabled) return
        runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_NACK, 30) }
    }

    fun haptic(ms: Long = 10L) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun release() {
        runCatching { toneGen?.release() }
    }
}
