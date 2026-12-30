package io.github.dizag.trackpad.core

/** A scheduled action that can still be withdrawn. */
fun interface Cancellable {
    fun cancel()
}

/** The only source of time. Blocks run on the caller's thread, later, never inside [at]. */
interface Scheduler {
    fun nowMs(): Long

    fun at(timeMs: Long, block: () -> Unit): Cancellable
}
