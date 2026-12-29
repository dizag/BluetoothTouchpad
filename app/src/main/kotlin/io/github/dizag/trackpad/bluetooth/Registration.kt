package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

interface RegistrationOutcome {
    fun onRegistered()

    /** Every try was refused or left unanswered. */
    fun onRefused()

    /** A registration that was there is gone. */
    fun onRevoked()
}

/**
 * Gets this app registered and watches that it stays so. Until the first yes, a refusal, a no or
 * silence may only mean that an earlier registration is still leaving, so the request is taken
 * back and made again a little later.
 */
class Registration(
    private val registrar: Registrar,
    private val scheduler: Scheduler,
    private val outcome: RegistrationOutcome,
) {
    private var timer: Cancellable? = null
    private var retriesLeft = RETRIES

    /** A request was taken and its answer has not come. */
    private var awaiting = false

    var registered = false
        private set

    fun begin() {
        if (!registrar.register()) return retry()
        awaiting = true
        after(ANSWER_TIMEOUT_MS) { retry() }
    }

    /** What the system says; between a try and the next one it is about the past. */
    fun answer(yes: Boolean) {
        when {
            yes && awaiting -> {
                awaiting = false
                timer?.cancel()
                registered = true
                outcome.onRegistered()
            }
            !yes && registered -> {
                registered = false
                outcome.onRevoked()
            }
            !yes && awaiting -> retry()
        }
    }

    fun cancel() {
        timer?.cancel()
    }

    private fun retry() {
        awaiting = false
        timer?.cancel()
        if (retriesLeft-- == 0) return outcome.onRefused()
        // The system keeps even a refused request and then refuses all that follow.
        registrar.unregister()
        after(RETRY_DELAY_MS) { begin() }
    }

    private fun after(ms: Long, block: () -> Unit) {
        timer = scheduler.at(scheduler.nowMs() + ms, block)
    }

    private companion object {
        const val ANSWER_TIMEOUT_MS = 2_000L
        const val RETRY_DELAY_MS = 250L
        const val RETRIES = 4
    }
}
