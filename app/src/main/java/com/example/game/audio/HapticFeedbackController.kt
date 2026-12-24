package com.example.game.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Lightweight, API-safe short haptic feedback helper for hits, explosions, and boost.
 */
class HapticFeedbackController(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    @Volatile
    var isEnabled: Boolean = true

    fun pulseLight() = vibrate(durationMs = 18L, amplitude = 90)

    fun pulseExplosion() = vibrate(durationMs = 30L, amplitude = 155)

    fun pulseHeavyHit() = vibrate(durationMs = 60L, amplitude = 220)

    fun pulseBoost() = vibrate(durationMs = 24L, amplitude = 120)

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!isEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Gracefully ignore devices restricting vibration
        }
    }
}
