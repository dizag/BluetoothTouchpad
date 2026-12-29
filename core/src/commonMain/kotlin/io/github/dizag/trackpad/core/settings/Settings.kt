package io.github.dizag.trackpad.core.settings

import io.github.dizag.trackpad.core.motion.MotionConfig

/** What the user can change. */
data class Settings(
    /** Multiplies the movement of the cursor. */
    val cursorSpeed: Float = 1f,
    /** A swipe to the side goes back and forward instead of changing the desktop. */
    val swipeNavigates: Boolean = false,
) {
    /** The same settings with every value inside what the app accepts. */
    fun sanitized(limits: MotionConfig = MotionConfig()): Settings {
        val speed = if (cursorSpeed.isNaN()) Settings().cursorSpeed else cursorSpeed
        return copy(cursorSpeed = speed.coerceIn(limits.minSpeed, limits.maxSpeed))
    }

    /** [base] as the user wants it. */
    fun applyTo(base: MotionConfig): MotionConfig = base.copy(speed = cursorSpeed)
}
