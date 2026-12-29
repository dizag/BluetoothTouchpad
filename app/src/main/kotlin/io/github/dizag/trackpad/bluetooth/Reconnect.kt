package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** Keeps the app from calling computers by itself for a while. */
interface ReconnectPause {
    /** For [ms] from now, or until [resume]. */
    fun pause(ms: Long)

    fun resume()
}

/**
 * When to try to connect again. A try that falls due during a pause is made when the pause ends.
 * Whom to try, and whether that still makes sense, is for [tryAgain].
 */
class Reconnect(
    private val scheduler: Scheduler,
    private val tryAgain: () -> Unit,
) : ReconnectPause {
    private var wait: Cancellable? = null
    private var pause: Cancellable? = null

    /** A try fell due during the pause. */
    private var owed = false
    private var failures = 0

    /** Nobody is there: tries after the next delay. */
    fun later() {
        drop()
        val seconds = DELAYS_S[minOf(failures++, DELAYS_S.lastIndex)]
        wait = scheduler.at(scheduler.nowMs() + seconds * 1000, ::now)
    }

    fun now() {
        drop()
        if (pause == null) tryAgain() else owed = true
    }

    /** Gives up the try that is waiting. */
    fun drop() {
        wait?.cancel()
        wait = null
        owed = false
    }

    /** Gives it up and starts the delays from the beginning. */
    fun reset() {
        drop()
        failures = 0
    }

    override fun pause(ms: Long) {
        pause?.cancel()
        pause = scheduler.at(scheduler.nowMs() + ms, ::resume)
    }

    override fun resume() {
        pause?.cancel()
        pause = null
        if (owed) now()
    }

    private companion object {
        val DELAYS_S = listOf(1L, 2, 5, 10, 20, 30)
    }
}
