package io.github.dizag.magnifier

import io.github.dizag.shared.TaskQueue
import java.util.concurrent.Executors

/** A thread of its own that lives as long as the process. */
class WorkerThread(name: String) : TaskQueue {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, name) }

    override fun post(block: () -> Unit) {
        executor.execute(block)
    }
}
