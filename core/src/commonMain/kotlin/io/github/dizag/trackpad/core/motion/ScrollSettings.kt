package io.github.dizag.trackpad.core.motion

/** The user's choices about scrolling. */
data class ScrollSettings(val speed: Float = 1f, val inertia: Boolean = true, val invert: Boolean = false)
