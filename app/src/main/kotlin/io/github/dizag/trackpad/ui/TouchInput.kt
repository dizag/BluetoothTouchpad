package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.gesture.TouchFrame

/** All a touch surface knows about where its touches go. */
interface TouchInput {
    fun onFrame(f: TouchFrame)

    /** The touch in progress was taken away and means nothing. */
    fun onCancel()
}
