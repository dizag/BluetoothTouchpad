package io.github.dizag.shared

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThreadQueueTest {
    @Test
    fun runsBlocksInOrderOnItsNamedThread() {
        val queue = ThreadQueue("kitchen")
        val ran = mutableListOf<Pair<Int, String>>()
        val done = CountDownLatch(1)

        repeat(100) { number -> queue.post { ran.add(number to Thread.currentThread().name) } }
        queue.post { done.countDown() }

        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(List(100) { it to "kitchen" }, ran)
    }
}
