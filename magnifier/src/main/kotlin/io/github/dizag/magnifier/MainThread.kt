package io.github.dizag.magnifier

import android.os.Handler
import android.os.Looper

/** The thread of the screen. */
class MainThread : TaskQueue {
    private val handler = Handler(Looper.getMainLooper())

    override fun post(block: () -> Unit) {
        handler.post(block)
    }
}
