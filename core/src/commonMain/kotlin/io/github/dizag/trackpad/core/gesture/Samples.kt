package io.github.dizag.trackpad.core.gesture

import kotlin.math.hypot

/** A position or a speed on the pad. */
internal data class Point(val x: Float, val y: Float) {
    fun distanceTo(other: Point) = hypot(other.x - x, other.y - y)

    /** The point [distance] away on the way to [other]. */
    fun towards(other: Point, distance: Float): Point {
        val share = distance / distanceTo(other)
        return Point(x + (other.x - x) * share, y + (other.y - y) * share)
    }

    companion object {
        val ZERO = Point(0f, 0f)
    }
}

internal fun Finger.distanceTo(other: Finger) = hypot(other.x - x, other.y - y)

/** The middle of the fingers. */
internal fun TouchFrame.centre() = Point(
    fingers.sumOf { it.x.toDouble() }.toFloat() / fingers.size,
    fingers.sumOf { it.y.toDouble() }.toFloat() / fingers.size,
)

/** The time between two samples of a moving finger. */
internal fun GestureConfig.sampleMs(fromMs: Long, toMs: Long) = (toMs - fromMs).coerceAtMost(maxSampleGapMs)
