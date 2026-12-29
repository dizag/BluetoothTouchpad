package io.github.dizag.trackpad.core.settings

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.motion.MotionConfig

/** What the user can change. */
data class Settings(
    /** Multiplies the movement of the cursor. */
    val cursorSpeed: Float = 1f,
    /** A swipe to the side goes back and forward instead of changing the desktop. */
    val swipeNavigates: Boolean = false,
    /** Spoken names of punctuation marks become the marks. */
    val spokenPunctuation: Boolean = true,
    /** A new line is typed with Enter, which many chats take for "send". */
    val newLineIsEnter: Boolean = false,
    /** A short vibration for each press on the arrows and numbers panels. */
    val keyVibration: Boolean = true,
) {
    /** The same settings with every value inside what the app accepts. */
    fun sanitized(limits: MotionConfig = MotionConfig()): Settings {
        val speed = if (cursorSpeed.isNaN()) Settings().cursorSpeed else cursorSpeed
        return copy(cursorSpeed = speed.coerceIn(limits.minSpeed, limits.maxSpeed))
    }

    fun newLineStroke(): KeyStroke =
        KeyStroke(Keys.ENTER, if (newLineIsEnter) 0 else Mods.SHIFT)

    /** [base] as the user wants it. */
    fun applyTo(base: MotionConfig): MotionConfig = base.copy(speed = cursorSpeed)
}
