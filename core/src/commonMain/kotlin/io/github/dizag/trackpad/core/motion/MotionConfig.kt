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
    val scroll: ScrollConfig = ScrollConfig(),
)

/**
 * The curve of the scrolling. A wheel step takes [coarseStepDp] of finger movement; with the fine
 * steps a whole notch takes [fineNotchDp]. A finger that lets go at [startDpPerMs] or faster
 * leaves inertia: it is stepped every [stepMs], its speed falls by e every [decayMs] and it ends
 * under [stopDpPerMs]. The user's speed is kept from [minSpeed] to [maxSpeed].
 */
data class ScrollConfig(
    val coarseStepDp: Float = 12f,
    val fineNotchDp: Float = 40f,
    val stepMs: Long = 8,
    val decayMs: Float = 325f,
    val startDpPerMs: Float = 0.15f,
    val stopDpPerMs: Float = 0.02f,
    val minSpeed: Float = 0.25f,
    val maxSpeed: Float = 4f,
)
