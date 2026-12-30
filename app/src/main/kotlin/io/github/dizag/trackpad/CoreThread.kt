package io.github.dizag.trackpad

import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import io.github.dizag.shared.TaskQueue
import io.github.dizag.trackpad.core.Scheduler

/** The one thread of the core. It lives as long as the process. */
class CoreThread private constructor(private val handler: Handler) :
    Scheduler by HandlerScheduler(handler),
    TaskQueue {
    constructor() : this(
        Handler(HandlerThread("core", Process.THREAD_PRIORITY_URGENT_DISPLAY).apply { start() }.looper),
    )

    override fun post(block: () -> Unit) {
        handler.post(block)
    }
}
