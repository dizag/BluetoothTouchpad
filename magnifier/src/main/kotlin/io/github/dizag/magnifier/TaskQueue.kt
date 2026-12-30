package io.github.dizag.magnifier

import java.util.concurrent.Executor

/** Runs blocks one after another on a thread of its own. */
fun interface TaskQueue {
    fun post(block: () -> Unit)
}

/** For libraries that know only the threads of Java. */
fun TaskQueue.asExecutor() = Executor { task -> post(task::run) }
