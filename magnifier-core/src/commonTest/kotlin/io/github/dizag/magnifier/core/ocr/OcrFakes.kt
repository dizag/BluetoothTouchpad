package io.github.dizag.magnifier.core.ocr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt

const val WHITE = 0xFFFFFFFF.toInt()
const val BLACK = 0xFF000000.toInt()

fun radians(degrees: Int): Float = radians(degrees.toFloat())

fun radians(degrees: Float): Float = (degrees * PI / 180).toFloat()

/** A straight line of text, level unless told otherwise. */
fun straight(centreX: Float, centreY: Float, length: Float, height: Float, angle: Float = 0f) =
    LineBox(centreX, centreY, length, height, angle, LineCurve(floatArrayOf(0f)))

/** [bend] is how far the ends of an arc, 1 at the ends and 0 in the middle, leave the axis. */
fun arc(bend: Float) = LineCurve(floatArrayOf(bend, -4 * bend, 4 * bend))

/** Whether the middle of a pixel lies in the band of [line]. */
fun covers(line: LineBox, x: Int, y: Int): Boolean {
    val axis = Axis(line.angle)
    val along = axis.along(x + 0.5f - line.centreX, y + 0.5f - line.centreY)
    val across = axis.across(x + 0.5f - line.centreX, y + 0.5f - line.centreY)
    return abs(along) <= line.length / 2 &&
        abs(across - line.curve.offsetAt(along / line.length + 0.5f)) <= line.height / 2
}

fun pictureOf(width: Int, height: Int, colour: (x: Int, y: Int) -> Int) =
    Picture(width, height, IntArray(width * height) { colour(it % width, it / width) })

fun maskOf(width: Int, height: Int, vararg lines: LineBox, score: Float = 0.9f): Mask {
    val values = FloatArray(width * height)
    for (line in lines) {
        // No point of the line is farther from its centre in x or in y.
        val reach = (line.length + line.height).toInt() / 2 + 60
        val x = line.centreX.toInt()
        val y = line.centreY.toInt()
        for (row in maxOf(0, y - reach) until minOf(height, y + reach)) {
            for (column in maxOf(0, x - reach) until minOf(width, x + reach)) {
                if (covers(line, column, row)) values[row * width + column] = score
            }
        }
    }
    return Mask(width, height, values)
}

object OneByOne : Parallel {
    override fun <T, R> map(items: List<T>, work: (T) -> R): List<R> = items.map(work)
}

/**
 * A line of print for the fake networks: its red says which text it is, its green how surely it is read, and its right
 * end has some blue, by which it is known to be upright.
 */
class Print(val line: LineBox, private val text: Int, private val percent: Int) {
    fun colourAt(x: Int): Int {
        val blue = if (x > line.centreX + line.length / 4) 100 else 0
        return BLACK or (text * TEXT_STEP shl 16) or (percent shl 8) or blue
    }
}

const val TEXT_STEP = 8

fun pageOf(width: Int, height: Int, prints: List<Print>) = pictureOf(width, height) { x, y ->
    prints.firstOrNull { covers(it.line, x, y) }?.colourAt(x) ?: WHITE
}

/** Marks all that is not white. */
class FakeDetection : Network {
    var runs = 0

    override fun run(input: Tensor): Tensor {
        runs++
        val (_, _, height, width) = input.shape
        val mask = FloatArray(width * height) { if (input.values[it] < 1.5f) 0.9f else 0f }
        return Tensor(listOf(1, 1, height, width), mask)
    }
}

/** Knows the text of a [Print] by its colours. One that is not upright is read as the first text, and weakly. */
class FakeReading(private val texts: List<String>) : Network {
    val read = mutableListOf<String>()
    val reader = LineReader(this, CtcDecoder(texts))

    override fun run(input: Tensor): Tensor {
        val (_, _, height, width) = input.shape
        fun colour(plane: Int, x: Int): Int =
            ((input.values[(plane * height + height / 2) * width + x] + 1) * 127.5f).roundToInt()

        val upright = colour(0, width * 3 / 10) < 50 && colour(0, width * 8 / 10) in 50..127 && width > 320
        val text = if (upright) (colour(2, width * 3 / 10) / TEXT_STEP.toFloat()).roundToInt() else 0
        read.add(texts[text])
        val scores = FloatArray(texts.size + 2)
        scores[text + 1] = if (upright) colour(1, width * 3 / 10) / 100f else 0.1f
        return Tensor(listOf(1, 1, scores.size), scores)
    }
}
