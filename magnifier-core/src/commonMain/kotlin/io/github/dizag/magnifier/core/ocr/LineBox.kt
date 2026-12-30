package io.github.dizag.magnifier.core.ocr

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Where a line of text is on a picture. [angle], in radians, is from -45 to 45 degrees and grows clockwise; [length] is
 * measured along it, also for a letter that is taller than wide.
 */
data class LineBox(
    val centreX: Float,
    val centreY: Float,
    val length: Float,
    val height: Float,
    val angle: Float,
    val curve: LineCurve,
) {
    private val axis = Axis(angle)

    /** Of the place [along] the axis and [across] it, both from the centre. */
    internal fun xAt(along: Float, across: Float): Float = centreX + axis.x(along, across)
    internal fun yAt(along: Float, across: Float): Float = centreY + axis.y(along, across)

    /** The same line on the picture made [scaleX] times as wide and [scaleY] times as high. */
    internal fun scaled(scaleX: Float, scaleY: Float): LineBox {
        val x = axis.x(along = 1f, across = 0f) * scaleX
        val y = axis.y(along = 1f, across = 0f) * scaleY
        val alongScale = hypot(x, y)
        val acrossScale = scaleX * scaleY / alongScale
        return LineBox(
            centreX = centreX * scaleX,
            centreY = centreY * scaleY,
            length = length * alongScale,
            height = height * acrossScale,
            angle = atan2(y, x),
            curve = curve.times(acrossScale),
        )
    }
}
