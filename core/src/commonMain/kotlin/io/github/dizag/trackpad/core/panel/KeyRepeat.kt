package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * Repeats a key as the computer would if the key were down there. The computer is not left to do it:
 * it goes on until the release arrives, and on a slow link that is too late.
 */
internal class KeyRepeat(
    private val held: HeldKeys,
    private val scheduler: Scheduler,
    private val delayMs: Long = 500,
    /** Longer than the link takes for a key, so that no repeats pile up. */
    private val intervalMs: Long = 40,
) {
    private var next: Cancellable? = null

    /** [stroke] was just sent; it repeats from here until [stop], or until it is refused. */
    fun start(stroke: KeyStroke) {
        stop()
        repeatAt(scheduler.nowMs() + delayMs, stroke)
    }

    fun stop() {
        next?.cancel()
        next = null
    }

    private fun repeatAt(timeMs: Long, stroke: KeyStroke) {
        next = scheduler.at(timeMs) {
            if (held.tap(stroke)) repeatAt(scheduler.nowMs() + intervalMs, stroke)
        }
    }
}
