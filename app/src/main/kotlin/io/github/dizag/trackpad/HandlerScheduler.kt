package io.github.dizag.trackpad

import android.os.Handler
import android.os.SystemClock
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** Time on the thread of [handler]. */
class HandlerScheduler(private val handler: Handler) : Scheduler {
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
