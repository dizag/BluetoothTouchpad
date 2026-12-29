package io.github.dizag.trackpad

import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** The one thread of the core. It lives as long as the process. */
class CoreThread : Scheduler, TaskQueue {
    private val thread = HandlerThread("core", Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }
    private val handler = Handler(thread.looper)

    override fun post(block: () -> Unit) {
        handler.post(block)
    }

    /** The same clock as MotionEvent.eventTime. */
    override fun nowMs(): Long = SystemClock.uptimeMillis()

    override fun at(timeMs: Long, block: () -> Unit): Cancellable {
        val task = Runnable(block)
        handler.postAtTime(task, timeMs)
        return object : Cancellable {
            override fun cancel() = handler.removeCallbacks(task)
        }
    }
}
