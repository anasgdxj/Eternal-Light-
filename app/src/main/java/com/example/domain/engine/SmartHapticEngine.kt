package com.example.domain.engine

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object SmartHapticEngine {

    enum class TasbihPulseKind {
        SINGLE_TICK,
        MILESTONE_33,
        TARGET_COMPLETED
    }

    @Suppress("DEPRECATION")
    fun triggerTasbihPulse(context: Context, kind: TasbihPulseKind) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                when (kind) {
                    TasbihPulseKind.SINGLE_TICK -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(18L, 110))
                    }
                    TasbihPulseKind.MILESTONE_33 -> {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(
                                longArrayOf(0, 35, 65, 55),
                                intArrayOf(0, 150, 0, 210),
                                -1
                            )
                        )
                    }
                    TasbihPulseKind.TARGET_COMPLETED -> {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(
                                longArrayOf(0, 45, 70, 45, 70, 95),
                                intArrayOf(0, 160, 0, 190, 0, 240),
                                -1
                            )
                        )
                    }
                }
            } else {
                when (kind) {
                    TasbihPulseKind.SINGLE_TICK -> vibrator.vibrate(18L)
                    TasbihPulseKind.MILESTONE_33 -> vibrator.vibrate(longArrayOf(0, 35, 65, 55), -1)
                    TasbihPulseKind.TARGET_COMPLETED -> vibrator.vibrate(longArrayOf(0, 45, 70, 45, 70, 95), -1)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
