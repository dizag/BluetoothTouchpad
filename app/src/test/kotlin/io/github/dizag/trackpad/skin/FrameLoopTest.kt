package io.github.dizag.trackpad.skin

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FrameLoopTest {
    /** Time that passes only in frames and sleeps. */
    private class FakePause : FramePause {
        var now = 5_000_000_000L
        var longSleeps = 0

        /** How long nobody wakes the loop. */
        var quiet = 7_000_000_000L

        override fun nanos() = now

        override fun sleep(nanos: Long) {
            now += nanos
        }

        override fun sleepUntilWoken() {
            longSleeps++
            now += quiet
        }
    }

    private val pace = SkinConfig().pace
    private val frameSeconds = 1f / pace.framesPerSecond
    private val paceMs = 1000.0 / pace.framesPerSecond
    private val pause = FakePause()
    private val starts = mutableListOf<Long>()
    private val steps = mutableListOf<Float>()

    /** Runs as many frames as [moving] has, each of [frameMs]; each says whether something still moves. */
    private fun run(frameMs: Long, vararg moving: Boolean) {
        lateinit var loop: FrameLoop
        loop = FrameLoop(pause, pace) { seconds ->
            starts += pause.now
            steps += seconds
            pause.now += frameMs * 1_000_000
            if (starts.size == moving.size) loop.stop()
            moving[starts.size - 1]
        }
        loop.run()
    }

    private fun gapsMs() = starts.zipWithNext { a, b -> (b - a) / 1e6 }

    @Test
    fun itDrawsNoFasterThanThePace() {
        run(frameMs = 2, true, true, true)

        assertEquals(2, gapsMs().size)
        gapsMs().forEach { assertEquals(paceMs, it, 0.1) }
    }

    @Test
    fun aSlowFrameIsFollowedAtOnce() {
        run(frameMs = 30, true, true, true)

        assertEquals(listOf(30.0, 30.0), gapsMs())
        assertEquals(0.03f, steps.last(), 1e-6f)
    }

    @Test
    fun itSleepsWhenNothingMoves() {
        run(frameMs = 2, false, true, true)

        assertEquals(1, pause.longSleeps)
        assertEquals(3, starts.size)
    }

    @Test
    fun wakesDoNotMakeFramesComeFaster() {
        pause.quiet = 0

        run(frameMs = 2, false, false, true, false, false)

        gapsMs().forEach { assertTrue(it >= paceMs - 0.01, "$it ms between frames") }
        assertEquals(List(3) { frameSeconds }, steps.take(3))
        assertEquals(frameSeconds, steps.last())
    }

    @Test
    fun aWakeSoonAfterAFrameWaitsForTheNextTurn() {
        pause.quiet = 5_000_000

        run(frameMs = 2, false, false)

        assertEquals(paceMs, gapsMs().single(), 0.1)
    }

    @Test
    fun theFirstFrameAfterASleepIsAShortStep() {
        run(frameMs = 200, true, true, false, true)

        assertEquals(listOf(frameSeconds, pace.longestStep, pace.longestStep, frameSeconds), steps)
    }

    @Test
    fun aStoppedLoopDrawsNothing() {
        val loop = FrameLoop(pause, pace) { error("not to be drawn") }

        loop.stop()
        loop.run()

        assertTrue(loop.stopped)
    }

    @Test
    fun aWakeWhileDrawingIsNotLost() {
        val waker = Waker()
        val frames = CountDownLatch(2)
        val loop = FrameLoop(ThreadPause, pace) {
            if (frames.count == 2L) waker.wake()
            frames.countDown()
            false
        }
        val skin = thread(isDaemon = true) {
            waker.attach(Thread.currentThread())
            loop.run()
        }

        assertTrue(frames.await(LIMIT_MS, TimeUnit.MILLISECONDS))

        loop.stop()
        skin.join(LIMIT_MS)
        assertFalse(skin.isAlive)
    }

    @Test
    fun stopEndsASleepingLoop() {
        val drawn = CountDownLatch(1)
        val loop = FrameLoop(ThreadPause, pace) {
            drawn.countDown()
            false
        }
        val skin = thread(isDaemon = true) { loop.run() }
        assertTrue(drawn.await(LIMIT_MS, TimeUnit.MILLISECONDS))
        awaitSleep(skin)

        loop.stop()

        skin.join(LIMIT_MS)
        assertFalse(skin.isAlive)
    }

    @Test
    fun aWakeDoesNotCutTheSleepBetweenFrames() {
        val waker = Waker()
        waker.attach(Thread.currentThread())
        waker.wake()
        val start = System.nanoTime()

        ThreadPause.sleep(20_000_000)

        assertTrue(System.nanoTime() - start >= 20_000_000)
    }

    @Test
    fun aLateDetachKeepsTheNewThread() {
        val waker = Waker()
        val woken = Semaphore(0)
        val new = thread(isDaemon = true) {
            ThreadPause.sleepUntilWoken()
            woken.release()
        }
        val old = Thread {}
        waker.attach(old)
        waker.attach(new)
        waker.detach(old)

        waker.wake()

        assertTrue(woken.tryAcquire(LIMIT_MS, TimeUnit.MILLISECONDS))
    }

    private fun awaitSleep(thread: Thread) {
        val end = System.nanoTime() + LIMIT_MS * 1_000_000
        while (thread.state != Thread.State.WAITING && System.nanoTime() < end) Thread.sleep(1)
        assertEquals(Thread.State.WAITING, thread.state)
    }
}
