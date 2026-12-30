package io.github.dizag.trackpad.core.motion

/**
 * The curve of the pointer. A finger slower than [slowDpPerMs] moves the cursor [slowGain] counts
 * per dp, one faster than [fastDpPerMs] moves it [fastGain]; in between the gain rises linearly.
 * The user has two settings: [acceleration] multiplies only the rise above [slowGain], so slow and
 * precise movement stays as it is, and [speed] multiplies the whole result.
 */
data class MotionConfig(
    val slowDpPerMs: Float = 0.03f,
    val slowGain: Float = 1.5f,
    val fastDpPerMs: Float = 0.6f,
    val fastGain: Float = 5f,
    val speed: Float = 1f,
    val minSpeed: Float = 0.25f,
    val maxSpeed: Float = 4f,
    val acceleration: Float = 1f,
    val minAcceleration: Float = 0.25f,
    val maxAcceleration: Float = 4f,
    val scroll: ScrollConfig = ScrollConfig(),
)

/**
 * The curve of the scrolling. A wheel step takes [coarseStepDp] of finger movement; with the fine
 * steps a whole notch takes [fineNotchDp]; a Mac without them follows [mac], or [finerMac] once it
 * knows the wheel's resolution. A finger that
 * lets go at [startDpPerMs] or faster leaves inertia: it is stepped every [stepMs], its speed falls
 * by e every [decayMs] and it ends under [stopDpPerMs]. The user's speed is kept from [minSpeed] to [maxSpeed].
 */
data class ScrollConfig(
    val coarseStepDp: Float = 24f,
    val fineNotchDp: Float = 80f,
    val mac: AcceleratedWheelConfig = AcceleratedWheelConfig(),
    val finerMac: AcceleratedWheelConfig =
        AcceleratedWheelConfig(stepDp = 0.8f, stepsPerSecond = 700f, halfAtDpPerMs = 0.2f),
    val stepMs: Long = 8,
    val decayMs: Float = 325f,
    val startDpPerMs: Float = 0.15f,
    val stopDpPerMs: Float = 0.02f,
    val minSpeed: Float = 0.25f,
    val maxSpeed: Float = 4f,
)

/**
 * The curve for a computer that speeds the wheel up by itself. Moving fingers give up to
 * [stepsPerSecond], half of them at [halfAtDpPerMs], and one step more for every [stepDp].
 */
data class AcceleratedWheelConfig(
    val stepDp: Float = 60f,
    val stepsPerSecond: Float = 10.5f,
    val halfAtDpPerMs: Float = 0.02f,
)
