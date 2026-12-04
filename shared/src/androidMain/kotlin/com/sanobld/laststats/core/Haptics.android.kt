package com.sanobld.laststats.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Real vibrations: the phone's vibrator with the system's predefined effects (tick, click,
 * heavy click). The old way (view haptic feedback) was silent on many phones whose "touch
 * vibration" is off or weak; the app's own setting is still checked before (Haptics.kt).
 */
@Composable
actual fun rememberPlatformHaptics(): (M3Haptic) -> Unit {
    val view = LocalView.current
    return remember(view) {
        val vibrator: Vibrator? = runCatching {
            val ctx = view.context
            if (Build.VERSION.SDK_INT >= 31) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()?.takeIf { it.hasVibrator() }
        val fn: (M3Haptic) -> Unit = { type ->
            val done = vibrator != null && runCatching {
                when {
                    Build.VERSION.SDK_INT >= 29 -> {
                        val effect = when (type) {
                            M3Haptic.Selection -> VibrationEffect.EFFECT_TICK
                            M3Haptic.Light -> VibrationEffect.EFFECT_CLICK
                            M3Haptic.Medium -> VibrationEffect.EFFECT_CLICK
                            M3Haptic.Heavy -> VibrationEffect.EFFECT_HEAVY_CLICK
                        }
                        vibrator.vibrate(VibrationEffect.createPredefined(effect))
                    }
                    Build.VERSION.SDK_INT >= 26 -> {
                        val (ms, amp) = when (type) {
                            M3Haptic.Selection -> 8L to 60
                            M3Haptic.Light -> 12L to 110
                            M3Haptic.Medium -> 18L to 170
                            M3Haptic.Heavy -> 28L to 255
                        }
                        vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
                    }
                    else -> {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(if (type == M3Haptic.Heavy) 28L else 12L)
                    }
                }
            }.isSuccess
            if (!done) {
                val constant = when (type) {
                    M3Haptic.Selection -> HapticFeedbackConstants.CLOCK_TICK
                    M3Haptic.Light -> HapticFeedbackConstants.VIRTUAL_KEY
                    M3Haptic.Medium -> HapticFeedbackConstants.KEYBOARD_TAP
                    M3Haptic.Heavy -> HapticFeedbackConstants.LONG_PRESS
                }
                @Suppress("DEPRECATION")
                view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            }
        }
        fn
    }
}
