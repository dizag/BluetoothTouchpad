package io.github.dizag.magnifier.core.ocr

/**
 * How far the middle of a line of text leaves the straight axis of its [LineBox]. The offset is in points of the same
 * picture as the box, at a right angle to the axis, and positive to the side that is below the text. [factors] are
 * those of a polynomial of the part, the constant first.
 */
class LineCurve(private val factors: FloatArray) {
    /** [part] is 0 at the left end of the line and 1 at the right. */
    fun offsetAt(part: Float): Float {
        var sum = 0f
        for (index in factors.lastIndex downTo 0) sum = sum * part + factors[index]
        return sum
    }

    internal fun plus(offset: Float): LineCurve =
        LineCurve(factors.copyOf().also { it[0] += offset })

    internal fun times(scale: Float): LineCurve =
        LineCurve(FloatArray(factors.size) { factors[it] * scale })

    /** The same curve for a line that begins at the part [start] of this one and ends at its part [end]. */
    internal fun between(start: Float, end: Float): LineCurve {
        val result = FloatArray(factors.size)
        for (factor in factors.reversed()) {
            for (power in result.lastIndex downTo 1) {
                result[power] = result[power] * start + result[power - 1] * (end - start)
            }
            result[0] = result[0] * start + factor
        }
        return LineCurve(result)
    }
}
