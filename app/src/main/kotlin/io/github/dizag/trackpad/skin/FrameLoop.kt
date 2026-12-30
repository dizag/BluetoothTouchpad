package io.github.dizag.trackpad.skin

import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.LockSupport
import kotlin.math.min

private val NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1)
private val FRAME_NANOS = NANOS_PER_SECOND / SkinConfig.FRAMES_PER_SECOND
private const val FRAME_SECONDS = 1f / SkinConfig.FRAMES_PER_SECOND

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

/**
 * When to draw: at most [SkinConfig.FRAMES_PER_SECOND], and not at all while nothing moves.
 * [frame] gets the time it moves things by and says whether something still moves.
 */
class FrameLoop(private val pause: FramePause, private val frame: (seconds: Float) -> Boolean) {
    @Volatile
    var stopped = false
        private set

    @Volatile
    private var runner: Thread? = null

    /** Draws on this thread until [stop]. */
    fun run() {
        // Set before stopped is asked, so that stop either is seen here or sees the thread to wake.
        runner = Thread.currentThread()
        var seconds = FRAME_SECONDS
        while (!stopped) {
            val start = pause.nanos()
            val moving = frame(seconds)
            if (stopped) return
            if (moving) {
                val left = start + FRAME_NANOS - pause.nanos()
                if (left > 0) pause.sleep(left)
                seconds = min((pause.nanos() - start).toFloat() / NANOS_PER_SECOND, SkinConfig.LONGEST_STEP)
            } else {
                pause.sleepUntilWoken()
                seconds = FRAME_SECONDS
            }
        }
    }

    /** For good, after the frame in progress. Any thread; does not wait. */
    fun stop() {
        stopped = true
        LockSupport.unpark(runner)
    }
}
