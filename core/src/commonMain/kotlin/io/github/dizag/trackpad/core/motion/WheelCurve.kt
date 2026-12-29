package io.github.dizag.trackpad.core.motion

/** How much the wheel turns for the fingers. */
internal fun interface WheelCurve {
    /** The wheel's units for [dp] of movement, never negative, that took [ms]. */
    fun units(dp: Float, ms: Long): Float
}

/** The same for every speed: a computer that scrolls as far for each unit. */
internal class EvenWheel(private val unitsPerDp: Float) : WheelCurve {
    override fun units(dp: Float, ms: Long) = dp * unitsPerDp
}

/**
 * For a computer that speeds the wheel up by itself, as macOS does. It scrolls next to nothing for
 * steps rarer than about eight a second, and evenly for each one above that. So fingers that move
 * get those first steps at once, and their speed only adds to them.
 */
internal class AcceleratedWheel(private val config: AcceleratedWheelConfig) : WheelCurve {
    override fun units(dp: Float, ms: Long): Float {
        val even = dp / config.stepDp
        if (dp == 0f || ms <= 0) return even
        val speed = dp / ms
        val moving = speed / (speed + config.halfAtDpPerMs)
        return even + config.stepsPerSecond * moving * ms / 1000f
    }
}
