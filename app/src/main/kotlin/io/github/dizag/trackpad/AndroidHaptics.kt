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
            Buzz.HOLD -> VibrationEffect.EFFECT_HEAVY_CLICK
            // Nothing asks for these yet.
            Buzz.LISTENING, Buzz.NOTHING_HEARD, Buzz.NO_LINK -> return
        }
        executor.execute { vibrator.vibrate(VibrationEffect.createPredefined(effect)) }
    }
}
