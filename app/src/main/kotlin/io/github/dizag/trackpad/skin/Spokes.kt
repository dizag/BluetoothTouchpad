package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * [count] directions evenly around the origin, clockwise. Each is in the middle of its share of the
 * circle, and the share of the first begins at [start], in turns from the top.
 */
class Spokes(count: Int, start: Float) {
    val x = FloatArray(count) { sin(angle(it, count, start)) }
    val y = FloatArray(count) { -cos(angle(it, count, start)) }

    /** A line outwards along one of them, beginning [from] the origin. */
    fun draw(canvas: Canvas, index: Int, from: Float, length: Float, paint: Paint) {
        val to = from + length
        canvas.drawLine(x[index] * from, y[index] * from, x[index] * to, y[index] * to, paint)
    }

    private fun angle(index: Int, count: Int, start: Float) = (2 * PI * (start + (index + 0.5) / count)).toFloat()
}
