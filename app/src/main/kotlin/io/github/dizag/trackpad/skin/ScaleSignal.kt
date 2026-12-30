package io.github.dizag.trackpad.skin

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.os.Handler
import io.github.dizag.trackpad.core.Cancellable

/**
 * The speed of the system's animations changes; zero means that they are off. From Android 13.
 * [screens] is of the screens' thread.
 */
@SuppressLint("NewApi")
class ScaleSignal(private val screens: Handler) : Signal {
    override fun watch(onSignal: () -> Unit): Cancellable {
        val tell = Runnable(onSignal)
        // Called on a thread of the system's calls, although its documentation says the main one.
        val listener = ValueAnimator.DurationScaleChangeListener { screens.post(tell) }
        ValueAnimator.registerDurationScaleChangeListener(listener)
        // The system keeps the listener only weakly: what is returned here keeps it alive.
        return object : Cancellable {
            override fun cancel() {
                ValueAnimator.unregisterDurationScaleChangeListener(listener)
                screens.removeCallbacks(tell)
            }
        }
    }
}
