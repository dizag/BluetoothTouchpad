package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * The click of a one finger tap: at once, or with fast drag only when it is clear that no second
 * touch is going to drag.
 */
internal class TapClick(
    private val config: () -> GestureConfig,
    private val scheduler: Scheduler,
    private val emit: (Intent) -> Unit,
) {
    private var waiting = false
    private var timeout: Cancellable? = null

    fun tap(timeMs: Long) {
        when {
            // The second of two taps: both click now.
            waiting -> {
                flush()
                click()
            }
            config().fastDrag -> {
                waiting = true
                timeout = scheduler.at(timeMs + config().fastDragWaitMs, ::flush)
            }
            else -> click()
        }
    }

    /** Another touch has begun; it decides what becomes of a waiting click. */
    fun await() {
        timeout?.cancel()
    }

    /** A waiting click was a click after all. */
    fun flush() {
        if (drop()) click()
    }

    /** Forgets a waiting click; true if there was one. */
    fun drop(): Boolean {
        timeout?.cancel()
        return waiting.also { waiting = false }
    }

    private fun click() = emit(Intent.Click(MouseButton.LEFT))
}
