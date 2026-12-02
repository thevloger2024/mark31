package com.example.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticCue {
    TAP,
    LONG_PRESS,
    PICKUP,
    DROP,
    FOLDER_OPEN,
    PAGE_SNAP,
    ISLAND_MORPH,
    ERROR
}

class HapticsManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var enabled: Boolean = true

    fun trigger(cue: HapticCue) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (cue) {
                    HapticCue.TAP -> VibrationEffect.EFFECT_TICK
                    HapticCue.LONG_PRESS -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HapticCue.PICKUP -> VibrationEffect.EFFECT_CLICK
                    HapticCue.DROP -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HapticCue.FOLDER_OPEN -> VibrationEffect.EFFECT_CLICK
                    HapticCue.PAGE_SNAP -> VibrationEffect.EFFECT_TICK
                    HapticCue.ISLAND_MORPH -> VibrationEffect.EFFECT_CLICK
                    HapticCue.ERROR -> VibrationEffect.EFFECT_DOUBLE_CLICK
                }
                vib.vibrate(VibrationEffect.createPredefined(effectId))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val duration = when (cue) {
                    HapticCue.TAP, HapticCue.PAGE_SNAP -> 12L
                    HapticCue.LONG_PRESS, HapticCue.DROP -> 28L
                    else -> 18L
                }
                vib.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(15L)
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if vibration is restricted by battery saver or OEM policy.
        }
    }
}
