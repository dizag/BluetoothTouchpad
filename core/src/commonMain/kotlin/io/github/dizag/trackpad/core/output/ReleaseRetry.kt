package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/**
 * Sends the wanted state again while the computer keeps something down that nobody wants,
 * a limited number of times. Never holds anything else up by itself.
 */
internal class ReleaseRetry(
    private val scheduler: Scheduler,
    private val intervalMs: Long,
    private val isStuck: () -> Boolean,
    private val readyAtMs: () -> Long,
    private val resend: () -> Unit,
    private val afterAttempt: () -> Unit,
) {
    private var pending: Cancellable? = null
    private var attemptsLeft = 0

    val isPending: Boolean get() = pending != null

    /** Call after a send that failed; does nothing if nothing is stuck. */
    fun startIfStuck() {
        if (isPending || !isStuck()) return
        attemptsLeft = ATTEMPTS
        schedule(scheduler.nowMs() + intervalMs)
    }

    fun cancel() {
        pending?.cancel()
        pending = null
    }

    private fun schedule(timeMs: Long) {
        pending = scheduler.at(timeMs, ::attempt)
    }

    private fun attempt() {
        pending = null
        if (isStuck()) {
            val readyAtMs = readyAtMs()
            if (scheduler.nowMs() < readyAtMs) return schedule(readyAtMs)
            attemptsLeft--
            resend()
            if (attemptsLeft > 0 && isStuck()) schedule(scheduler.nowMs() + intervalMs)
        }
        afterAttempt()
    }

    private companion object {
        const val ATTEMPTS = 10
    }
}
