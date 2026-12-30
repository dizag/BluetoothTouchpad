package io.github.dizag.trackpad.skin

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.assertTrue

/**
 * Runs [work] while the skin's thread is stuck right after [read]. Fails if the work waits
 * for that thread.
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
        thread(isDaemon = true) {
            work()
            done.countDown()
        }
        assertTrue(done.await(5, TimeUnit.SECONDS), "the work waited for the skin")
    } finally {
        release.countDown()
    }
}
