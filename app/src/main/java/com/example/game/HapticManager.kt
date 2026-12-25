package com.example.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticEvent {
    LIGHT,
    HIT,
    PARRY,
    HEAVY,
    KO
}

/**
 * Tactile vibration feedback helper for ninja parkour moves, hits, parries, and KOs.
 * Uses the install-time VIBRATE permission and fails gracefully on emulators without motors.
 */
class HapticManager(context: Context) {
    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun play(event: HapticEvent) {
        if (!enabled) return
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (event) {
                    HapticEvent.LIGHT -> VibrationEffect.createOneShot(18L, 90)
                    HapticEvent.HIT -> VibrationEffect.createOneShot(32L, 170)
                    HapticEvent.PARRY -> VibrationEffect.createWaveform(longArrayOf(0, 22, 40, 32), intArrayOf(0, 180, 0, 240), -1)
                    HapticEvent.HEAVY -> VibrationEffect.createWaveform(longArrayOf(0, 48, 30, 56), intArrayOf(0, 220, 0, 255), -1)
                    HapticEvent.KO -> VibrationEffect.createWaveform(longArrayOf(0, 75, 45, 95, 45, 130), intArrayOf(0, 255, 0, 230, 0, 255), -1)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(
                    when (event) {
                        HapticEvent.LIGHT -> 18L
                        HapticEvent.HIT -> 32L
                        HapticEvent.PARRY -> 65L
                        HapticEvent.HEAVY -> 110L
                        HapticEvent.KO -> 220L
                    }
                )
            }
        } catch (_: Exception) {
            // Safe no-op on devices/emulators that block haptics
        }
    }
}
