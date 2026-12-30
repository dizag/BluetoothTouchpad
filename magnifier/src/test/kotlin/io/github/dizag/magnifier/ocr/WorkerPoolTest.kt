package io.github.dizag.magnifier.ocr

import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WorkerPoolTest {
    private val pool = WorkerPool(WORKERS)

    @AfterTest
    fun close() = pool.close()

    @Test
    fun resultsKeepTheirOrder() {
        val items = (1..12).toList()

        // The later ones are ready first.
        val results = pool.map(items) { Thread.sleep((12L - it) * 5); it * 10 }

        assertEquals(items.map { it * 10 }, results)
    }

    @Test
    fun neverMoreThanTheGivenWorkers() {
        val working = AtomicInteger()
        val most = AtomicInteger()
        val together = CyclicBarrier(WORKERS) // nobody passes before all the workers are here

        pool.map((1..WORKERS * 4).toList()) {
            most.accumulateAndGet(working.incrementAndGet(), ::maxOf)
            together.await(5, TimeUnit.SECONDS)
            Thread.sleep(20)
            working.decrementAndGet()
        }

        assertEquals(WORKERS, most.get())
    }

    @Test
    fun failureReachesTheCallerAndThePoolStillWorks() {
        val ended = AtomicInteger()

        val failure = assertFailsWith<UnsatisfiedLinkError> {
            pool.map((1..8).toList()) {
                if (it == 2) throw UnsatisfiedLinkError("first")
                Thread.sleep(20)
                ended.incrementAndGet()
                check(it != 7) { "second" }
            }
        }

        assertEquals("first", failure.message)
        assertEquals(7, ended.get()) // nothing is still at work when the caller learns of it
        assertEquals(listOf(2, 3), pool.map(listOf(1, 2)) { it + 1 })
    }

    private companion object {
        const val WORKERS = 3
    }
}
