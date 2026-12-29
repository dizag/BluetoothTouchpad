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
}
