package io.github.dizag.trackpad.core.gesture

/** All the gestures need to know about inertia. */
fun interface InertiaQuery {
    fun isRunning(): Boolean
}
