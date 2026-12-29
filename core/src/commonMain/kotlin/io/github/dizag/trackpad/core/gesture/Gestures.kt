package io.github.dizag.trackpad.core.gesture

/** Where the touches go. */
interface Gestures {
    fun onFrame(f: TouchFrame)

    /** The touch in progress means nothing any more, until all fingers are up. */
    fun cancel()
}
