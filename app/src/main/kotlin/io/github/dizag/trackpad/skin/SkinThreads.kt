package io.github.dizag.trackpad.skin

import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/** One run of the skin's thread. */
class Drawing internal constructor(
    private val loop: FrameLoop,
    private val thread: Thread,
    private val longestWaitMs: Long,
) {
    /** For good, after the frame in progress. Does not wait. */
    fun stop() = loop.stop()

    fun awaitEnd() = thread.join()

    /** For the screen's thread: one that hangs is not waited for. */
    fun awaitEndBriefly() = thread.join(longestWaitMs)
}

/**
 * Starts the threads that draw. One for the whole app, so that at most one of them draws,
 * also while a turned phone has both the old and the new surface. [beforeStart] is called on
 * the thread that starts, [onThread] first on each new one. For the screens' thread, which
 * never waits here.
 */
class SkinThreads(
    private val waker: Waker,
    private val fault: SkinFault,
    private val pace: Pace,
    private val longestWaitMs: Long,
    private val onThread: () -> Unit,
    private val beforeStart: () -> Unit,
) {
    /** Emptied when its thread ends, or it would keep the screen it drew on. */
    private val last = AtomicReference<Drawing?>()

    /**
     * Stops the last thread; a new one calls [prepare] and then [frame] in a [FrameLoop], once
     * the last has ended. Null if the skin has failed.
     */
    fun start(prepare: () -> Unit, frame: (seconds: Float) -> Boolean): Drawing? = fault.guarded {
        var before = last.get()
        before?.stop()
        beforeStart()
        val loop = FrameLoop(ThreadPause, pace, frame)
        lateinit var drawing: Drawing
        val thread = thread(start = false, name = "skin") {
            before?.awaitEnd()
            // Or every thread would keep all those before it, with their scenes.
            before = null
            draw(loop, prepare)
            last.compareAndSet(drawing, null)
        }
        drawing = Drawing(loop, thread, longestWaitMs)
        last.set(drawing)
        thread.start()
        drawing
    }

    private fun draw(loop: FrameLoop, prepare: () -> Unit) {
        if (loop.stopped) return
        val thread = Thread.currentThread()
        waker.attach(thread)
        try {
            onThread()
            prepare()
            loop.run()
        } catch (e: Throwable) {
            // After the stop the surface may be gone from under the frame in progress.
            if (!loop.stopped) fault.hit(e)
        } finally {
            waker.detach(thread)
        }
    }
}
