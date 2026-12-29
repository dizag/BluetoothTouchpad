package io.github.dizag.trackpad

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics
import java.util.concurrent.Executor

/** Vibrates the phone. The call to the system is made on [executor], not on the caller's thread. */
class AndroidHaptics(context: Context, private val executor: Executor) : Haptics {
    private val vibrator = context.getSystemService(Vibrator::class.java)

    override fun play(b: Buzz) {
        val effect = when (b) {
            Buzz.HOLD -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            Buzz.LISTENING -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            Buzz.NOTHING_HEARD -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            Buzz.KEY -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            Buzz.NO_LINK -> VibrationEffect.createOneShot(LONG_MS, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        executor.execute { vibrator.vibrate(effect) }
    }

    private companion object {
        const val LONG_MS = 400L
    }
}
