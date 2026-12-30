package io.github.dizag.magnifier

/** Runs blocks one after another on a thread of its own. */
fun interface TaskQueue {
    fun post(block: () -> Unit)
}
