package io.github.dizag.trackpad

/** Runs blocks one after another on a thread of its own. */
interface TaskQueue {
    fun post(block: () -> Unit)
}
