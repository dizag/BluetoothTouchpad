package io.github.dizag.trackpad.core.motion

/** Scrolling as the fingers ask for it. */
interface Scroller {
    /** Movement of the fingers in dp, y growing downwards, and how long it took. */
    fun scroll(dx: Float, dy: Float, dtMs: Long)

    /** The fingers let go at this speed, in dp/ms. */
    fun fling(vx: Float, vy: Float)

    fun stop()
}

/** What the life of the link and of the screen changes about scrolling. */
interface ScrollControl {
    /** Whether the computer takes the fine steps. */
    var fine: Boolean

    /** Ends the inertia; nothing more is scrolled. */
    fun stop()
}
