package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** At most one pending call of [action], at the earliest time asked for. */
internal class Wakeup(private val scheduler: Scheduler, private val action: () -> Unit) {
    private var pending: Cancellable? = null
    private var dueMs = 0L

    fun at(timeMs: Long) {
        if (pending != null && dueMs <= timeMs) return
        pending?.cancel()
        dueMs = timeMs
        pending = scheduler.at(timeMs) {
            pending = null
            action()
        }
    }

    fun cancel() {
        pending?.cancel()
        pending = null
    }
}
