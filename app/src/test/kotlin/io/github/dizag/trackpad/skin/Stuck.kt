package io.github.dizag.trackpad.skin

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.assertTrue

/**
 * Runs [work] while another thread has done [read] and stands still. Fails if the work waits
 * for anything that reading left held; a reader stopped in the middle of a read is not tried.
 * What [work] throws is thrown here.
 */
fun whileTheSkinHangs(read: () -> Unit, work: () -> Unit) {
    val stuck = CountDownLatch(1)
    val release = CountDownLatch(1)
    val done = CountDownLatch(1)
    thread(isDaemon = true) {
        read()
        stuck.countDown()
        release.await(10, TimeUnit.SECONDS)
    }
    try {
        assertTrue(stuck.await(5, TimeUnit.SECONDS), "the reader did not start")
        var failure: Throwable? = null
        thread(isDaemon = true) {
            try {
                work()
            } catch (e: Throwable) {
                failure = e
            } finally {
                done.countDown()
            }
        }
        assertTrue(done.await(5, TimeUnit.SECONDS), "the work waited for the skin")
        failure?.let { throw it }
    } finally {
        release.countDown()
    }
}
