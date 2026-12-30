package com.morningos.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Battery-safe, system-respecting Android haptic helper for tactile interactions.
 * - Uses VibrationEffect.startComposition() on API 30+ when supported.
 * - Falls back to VibrationEffect.createPredefined() on API 29 (Q).
 * - Falls back to View.performHapticFeedback() on minSdk 26–28.
 * - Respects both Android system haptics and the in-app Haptic Feedback toggle.
 */
object MorningHaptics {
    @Volatile
    var enabled: Boolean = true

    private fun getVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()?.takeIf { runCatching { it.hasVibrator() }.getOrDefault(false) }

    private fun systemHapticsAllowed(view: View): Boolean =
        enabled && view.isHapticFeedbackEnabled

    fun tick(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun uncheck(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            val vib = getVibrator(view.context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vib != null) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    fun longPressSkip(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    fun confirm(view: View) {
        taskComplete(view)
    }

    /**
     * Standard task / Morning step check: crisp tick -> 25ms -> confirm click.
     */
    fun taskComplete(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            val vib = getVibrator(view.context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib != null &&
                vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
            ) {
                val comp = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 25)
                    .compose()
                vib.vibrate(comp)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vib != null) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
                view.performHapticFeedback(constant)
            }
        }
    }

    /**
     * Top-3 task / Habit check: warmer rising pop.
     */
    fun topOrHabitComplete(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            val vib = getVibrator(view.context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && vib != null &&
                vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK
                )
            ) {
                val comp = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.5f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.4f, 55)
                    .compose()
                vib.vibrate(comp)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib != null &&
                vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
            ) {
                val comp = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.4f, 55)
                    .compose()
                vib.vibrate(comp)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vib != null) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
        }
    }

    /**
     * All Top-3 / Morning complete / Habit streak milestone: 3-beat rising cadence.
     */
    fun milestone(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            val vib = getVibrator(view.context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib != null) {
                val hasRise = vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
                if (hasRise) {
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.7f, 35)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 65)
                        .compose()
                    vib.vibrate(comp)
                    return@runCatching
                }
                if (vib.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_TICK,
                        VibrationEffect.Composition.PRIMITIVE_CLICK
                    )
                ) {
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.75f, 35)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 60)
                        .compose()
                    vib.vibrate(comp)
                    return@runCatching
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vib != null) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    fun softImpact(view: View) {
        if (!systemHapticsAllowed(view)) return
        runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
    }
}
