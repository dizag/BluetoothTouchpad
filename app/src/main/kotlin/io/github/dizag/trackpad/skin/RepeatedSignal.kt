package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** Gives [signal] at once and once more [delayMs] later, for what changes a little after it and has no signal. */
class RepeatedSignal(private val signal: Signal, private val scheduler: Scheduler, private val delayMs: Long) : Signal {
    override fun watch(onSignal: () -> Unit): Cancellable {
        var again: Cancellable? = null
        val first = signal.watch {
            again?.cancel()
            again = scheduler.at(scheduler.nowMs() + delayMs, onSignal)
            onSignal()
        }
        return object : Cancellable {
            override fun cancel() {
                first.cancel()
                again?.cancel()
            }
        }
    }
}
