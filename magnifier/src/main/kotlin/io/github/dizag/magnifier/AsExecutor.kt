package io.github.dizag.magnifier

import io.github.dizag.shared.TaskQueue
import java.util.concurrent.Executor

/** For libraries that know only the threads of Java. */
fun TaskQueue.asExecutor() = Executor { task -> post(task::run) }
