package io.github.dizag.trackpad.skin

import java.util.concurrent.locks.LockSupport
import kotlin.math.min

/** Time for a [FrameLoop], on its thread. */
interface FramePause {
    fun nanos(): Long

    /** Goes on until its time, whatever wakes the thread. */
    fun sleep(nanos: Long)

    /** Returns at once if the thread was woken since it last slept. May return with no reason. */
    fun sleepUntilWoken()
}

/** The real time, for a thread woken by [LockSupport.unpark]. */
object ThreadPause : FramePause {
    override fun nanos(): Long = System.nanoTime()

    override fun sleep(nanos: Long) {
        val end = nanos() + nanos
        while (true) {
            val left = end - nanos()
            if (left <= 0) return
            LockSupport.parkNanos(this, left)
        }
    }

    override fun sleepUntilWoken() = LockSupport.park(this)
}

/** Draws one frame. An interface of its own, because a Kotlin function would make an object for each time. */
fun interface Frame {
    /** Moves things by [seconds]. True while something still moves. */
    fun draw(seconds: Float): Boolean
}

/** When to draw: no faster than [pace], whatever wakes it, and not at all while nothing moves. */
class FrameLoop(
    private val pause: FramePause,
    private val pace: Pace,
    private val frame: Frame,
) {
    private val frameNanos = NANOS_PER_SECOND / pace.framesPerSecond
    private val frameSeconds = 1f / pace.framesPerSecond

    @Volatile
    var stopped = false
        private set

    @Volatile
    private var runner: Thread? = null

    /** Draws on this thread until [stop]. */
    fun run() {
        // Set before stopped is asked, so that stop either is seen here or sees the thread to wake.
        runner = Thread.currentThread()
        var seconds = frameSeconds
        while (!stopped) {
            val start = pause.nanos()
            val moving = frame.draw(seconds)
            if (stopped) return
            // Before the rest of the frame: that sleep may use up a wake, and then this one would miss it.
            if (!moving) pause.sleepUntilWoken()
            sleepOut(start)
            seconds = if (moving) secondsSince(start) else frameSeconds
        }
    }

    /** Until the frame that began at [start] has had its whole time. */
    private fun sleepOut(start: Long) {
        val left = start + frameNanos - pause.nanos()
        if (left > 0) pause.sleep(left)
    }

    private fun secondsSince(start: Long) =
        min(secondsOf(pause.nanos() - start), pace.longestStep)

    /** For good, after the frame in progress. Any thread; does not wait. */
    fun stop() {
        stopped = true
        LockSupport.unpark(runner)
    }
}
