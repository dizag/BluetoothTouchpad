package io.github.dizag.trackpad.core.settings

import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.motion.ScrollSettings

/** What the user can change. */
data class Settings(
    /** Multiplies the movement of the cursor. */
    val cursorSpeed: Float = MotionConfig().speed,
    /** Multiplies how much more the cursor gains from faster movement. */
    val cursorAcceleration: Float = MotionConfig().acceleration,
    /** A swipe to the side goes back and forward instead of changing the desktop. */
    val swipeNavigates: Boolean = false,
    /** Spoken names of punctuation marks become the marks. */
    val spokenPunctuation: Boolean = true,
    /** A new line is typed with Enter, which many chats take for "send". */
    val newLineIsEnter: Boolean = false,
    /** A short vibration for each press on the arrows and numbers panels. */
    val keyVibration: Boolean = true,
    /** A finger that is held and then moved drags. */
    val holdDrag: Boolean = GestureConfig().holdDrag,
    /** A tap and at once a second touch drags; every click then waits for that touch. */
    val fastDrag: Boolean = GestureConfig().fastDrag,
    /** A left and a right button are shown under the trackpad. */
    val visibleButtons: Boolean = false,
    /** Multiplies the scrolling. */
    val scrollSpeed: Float = ScrollSettings().speed,
    /** A fling carries on scrolling. */
    val scrollInertia: Boolean = ScrollSettings().inertia,
    /** The content moves against the fingers. */
    val scrollInvert: Boolean = ScrollSettings().invert,
) {
    /** The same settings with every value inside what the app accepts. */
    fun sanitized(limits: MotionConfig = MotionConfig()): Settings {
        val default = Settings()
        val cursor = if (cursorSpeed.isNaN()) default.cursorSpeed else cursorSpeed
        val acceleration = if (cursorAcceleration.isNaN()) default.cursorAcceleration else cursorAcceleration
        val scroll = if (scrollSpeed.isNaN()) default.scrollSpeed else scrollSpeed
        return copy(
            cursorSpeed = cursor.coerceIn(limits.minSpeed, limits.maxSpeed),
            cursorAcceleration = acceleration.coerceIn(limits.minAcceleration, limits.maxAcceleration),
            scrollSpeed = scroll.coerceIn(limits.scroll.minSpeed, limits.scroll.maxSpeed),
        )
    }

    fun newLineStroke(): KeyStroke =
        KeyStroke(Keys.ENTER, if (newLineIsEnter) 0 else Mods.SHIFT)

    /** [base] as the user wants it. */
    fun applyTo(base: MotionConfig): MotionConfig =
        base.copy(speed = cursorSpeed, acceleration = cursorAcceleration)

    /** [base] as the user wants it. */
    fun applyTo(base: GestureConfig): GestureConfig = base.copy(holdDrag = holdDrag, fastDrag = fastDrag)

    fun scrollSettings() = ScrollSettings(scrollSpeed, scrollInertia, scrollInvert)
}
