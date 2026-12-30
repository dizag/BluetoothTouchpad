package io.github.dizag.magnifier.core.ocr

import kotlin.math.cos
import kotlin.math.sin

/**
 * A direction on a picture, whose y grows downwards. [angle] is in radians and grows clockwise. "Along" is measured in
 * the direction, "across" at a right angle to it, downwards when the angle is 0.
 */
internal class Axis(angle: Float) {
    private val cos = cos(angle)
    private val sin = sin(angle)

    fun along(x: Float, y: Float): Float = x * cos + y * sin
    fun across(x: Float, y: Float): Float = y * cos - x * sin

    fun x(along: Float, across: Float): Float = along * cos - across * sin
    fun y(along: Float, across: Float): Float = along * sin + across * cos
}
