package io.github.dizag.trackpad.core.motion

/**
 * The curve of the pointer. A finger slower than [slowDpPerMs] moves the cursor [slowGain] counts
 * per dp, one faster than [fastDpPerMs] moves it [fastGain]; in between the gain rises linearly.
 * [speed] is the user's setting and multiplies the result.
 */
data class MotionConfig(
    val slowDpPerMs: Float = 0.1f,
    val slowGain: Float = 1.0f,
    val fastDpPerMs: Float = 1.5f,
    val fastGain: Float = 3.5f,
    val speed: Float = 1f,
    val minSpeed: Float = 0.25f,
    val maxSpeed: Float = 4f,
)
