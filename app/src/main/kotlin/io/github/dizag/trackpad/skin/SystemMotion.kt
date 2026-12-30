package io.github.dizag.trackpad.skin

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import io.github.dizag.trackpad.HandlerScheduler

/**
 * False in battery saver and when animations are switched off in the system. Battery saver also
 * switches the animations off, and when it ends they come back a little after its signal. Before
 * Android 13 nothing tells of that, so the question is repeated [askAgainMs] later.
 */
fun motionAllowed(context: Context, askAgainMs: Long): MotionAllowed {
    val power = context.getSystemService(PowerManager::class.java)
    val screens = Handler(Looper.getMainLooper())
    val saver = SaverSignal(context)
    val signals = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(saver, ScaleSignal(screens))
    } else {
        listOf(RepeatedSignal(saver, HandlerScheduler(screens), askAgainMs))
    }
    return MotionAllowed(signals) { ValueAnimator.areAnimatorsEnabled() && !power.isPowerSaveMode }
}
