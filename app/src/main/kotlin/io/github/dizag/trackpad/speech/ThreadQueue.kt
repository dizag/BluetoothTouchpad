package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.TaskQueue
import java.util.concurrent.Executors

/** A thread of its own that lives as long as the process. */
class ThreadQueue(name: String) : TaskQueue {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, name) }

    override fun post(block: () -> Unit) {
        executor.execute(block)
    }
}
