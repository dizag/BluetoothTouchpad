package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.hid.MouseButton

/** A finger on the pad, in dp. */
data class Finger(val id: Int, val x: Float, val y: Float)

/** Every finger on the pad at one moment; an empty list means all are up. */
data class TouchFrame(val timeMs: Long, val fingers: List<Finger>)

/** What the user wants from the computer. */
sealed interface Intent {
    /** Finger movement in dp; [dtMs] is how long it takes at the finger's speed. */
    data class Move(val dx: Float, val dy: Float, val dtMs: Long) : Intent

    data class Click(val button: MouseButton) : Intent

    data class Press(val button: MouseButton) : Intent

    data class Release(val button: MouseButton) : Intent

    /** A finger has rested long enough: lifting it now means something else than a tap. */
    data object HoldArmed : Intent

    data class Swipe(val direction: Direction) : Intent

    /** The midpoint of two fingers moved, in dp; [dtMs] is how long it took. */
    data class Scroll(val dx: Float, val dy: Float, val dtMs: Long) : Intent

    /** The fingers of a scroll let go, moving at this speed in dp/ms. */
    data class ScrollEnd(val vx: Float, val vy: Float) : Intent

    /** A finger landed while the content was still scrolling by itself. */
    data object StopInertia : Intent

    /** Positive [steps] zoom in, negative zoom out. */
    data class Zoom(val steps: Int) : Intent
}

enum class Direction { LEFT, RIGHT, UP, DOWN }
