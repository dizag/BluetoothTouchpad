package io.github.dizag.magnifier.ocr

import io.github.dizag.magnifier.core.ocr.Parallel
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** Does the work on [workers] threads of its own. The work must not ask the same pool for more: it could wait forever. */
class WorkerPool(workers: Int = 6) : Parallel, AutoCloseable {
    private val executor = Executors.newFixedThreadPool(workers)

    /** The failure of the first item that has one is thrown here, after all the work has ended. */
    override fun <T, R> map(items: List<T>, work: (T) -> R): List<R> =
        executor.invokeAll(items.map { Callable { work(it) } }).map { resultOf(it) }

    override fun close() = executor.shutdown()

    /** The failure itself, so that the caller sees the same as without a pool. */
    private fun <R> resultOf(done: Future<R>): R = try {
        done.get()
    } catch (e: ExecutionException) {
        throw e.cause ?: e
    }
}
