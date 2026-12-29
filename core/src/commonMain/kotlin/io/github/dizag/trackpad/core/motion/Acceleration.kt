package io.github.dizag.trackpad.core.motion

import kotlin.math.hypot

/** Turns finger movement in dp into cursor counts, keeping the fractions for the next call. */
class Acceleration(private val config: () -> MotionConfig) {
    private var restX = 0f
    private var restY = 0f

    fun apply(dx: Float, dy: Float, dtMs: Long): Pair<Int, Int> {
        val c = config()
        val gain = gain(c, hypot(dx, dy) / dtMs.coerceAtLeast(1)) * c.speed.coerceIn(c.minSpeed, c.maxSpeed)
        val x = dx * gain + restX
        val y = dy * gain + restY
        val wholeX = x.toInt()
        val wholeY = y.toInt()
        restX = x - wholeX
        restY = y - wholeY
        return wholeX to wholeY
    }

    private fun gain(c: MotionConfig, dpPerMs: Float): Float {
        val position = ((dpPerMs - c.slowDpPerMs) / (c.fastDpPerMs - c.slowDpPerMs)).coerceIn(0f, 1f)
        val acceleration = c.acceleration.coerceIn(c.minAcceleration, c.maxAcceleration)
        return c.slowGain + position * (c.fastGain - c.slowGain) * acceleration
    }
}
