package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * Repeats a key as the computer would if the key were down there. The computer is not left to do it:
 * it goes on until the release arrives, and on a slow link that is too late.
 */
internal class KeyRepeat(
    private val held: HeldKeys,
    private val scheduler: Scheduler,
    /** How long a key is held before it repeats; null for one that never does. */
    private val delayMs: (KeyStroke) -> Long? = ::delayOf,
    /** Longer than the link takes for a key, so that no repeats pile up. */
    private val intervalMs: Long = 30,
) {
    private var next: Cancellable? = null

    /** [stroke] was just sent; if it repeats, it does from here until [stop], or until it is refused. */
    fun start(stroke: KeyStroke) {
        stop()
        val delay = delayMs(stroke) ?: return
        repeatAt(scheduler.nowMs() + delay, stroke)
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

/** The keys that are held on purpose, to go far or to delete much. */
private val heldOnPurpose = setOf(
    Keys.UP_ARROW, Keys.DOWN_ARROW, Keys.LEFT_ARROW, Keys.RIGHT_ARROW, Keys.BACKSPACE, Keys.DELETE,
)

private fun delayOf(stroke: KeyStroke): Long? = when (stroke.usage) {
    // Each time it is sent turns it over: repeated, it would end on or off by chance.
    Keys.CAPS_LOCK -> null
    in heldOnPurpose -> 300
    // A thumb often rests on any other key, and must not type it twice.
    else -> 500
}
