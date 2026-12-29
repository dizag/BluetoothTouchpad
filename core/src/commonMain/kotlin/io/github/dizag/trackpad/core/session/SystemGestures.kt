package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.gesture.Direction

/** Gestures that are meant for the computer's system, not for the pointer. */
interface SystemGestures {
    fun swipe(direction: Direction)

    /** Positive [steps] zoom in, negative zoom out. */
    fun zoom(steps: Int)
}
