package io.github.dizag.trackpad.ui

import android.os.SystemClock
import android.view.View
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler

/** Time on the thread of [view]. */
class ViewScheduler(private val view: View) : Scheduler {
    override fun nowMs(): Long = SystemClock.uptimeMillis()

    override fun at(timeMs: Long, block: () -> Unit): Cancellable {
        val task = Runnable(block)
        view.postDelayed(task, timeMs - nowMs())
        return object : Cancellable {
            override fun cancel() {
                view.removeCallbacks(task)
            }
        }
    }
}
