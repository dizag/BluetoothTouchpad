package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.core.reading.FrameLook
import kotlin.math.abs
import kotlin.math.pow

/** How long and how sensitively the camera gathered the light of a frame. */
data class Exposure(val timeNs: Long, val sensitivity: Int)

/** Measures the frames of one camera, one after another. */
class FrameMeter {
    private var latest: Long? = null
    private var blocksBefore: FloatArray? = null

    /** Whether a frame of this time is to be looked at. More than ten looks a second would only warm the phone. */
    fun isDue(timeMs: Long): Boolean = latest.let { it == null || timeMs - it >= PAUSE_MS }

    fun look(timeMs: Long, frame: GreyFrame, exposure: Exposure?): FrameLook {
        latest = timeMs
        val blocks = blocksOf(frame)
        val movement = blocksBefore?.takeIf { it.size == blocks.size }?.let { movement(it, blocks) } ?: UNKNOWN
        blocksBefore = blocks
        return FrameLook(timeMs, sharpness(frame), movement, lightOf(blocks.average().toFloat(), exposure))
    }

    private companion object {
        const val PAUSE_MS = 100L

        /** As much as if all had changed. */
        const val UNKNOWN = 1f
    }
}

private const val LEVELS = 256

/** The long side of a frame in blocks. So the size of the frame does not matter for the movement. */
private const val BLOCKS = 40

/** Every second row is enough for the edges of letters. */
private const val ROW_STEP = 2

/** With less between dark and light than this there is nothing printed, only grain. */
private const val LEAST_CONTRAST = 24

/** The share of a frame that may be brighter or darker than the print without being taken for it. */
private const val OUTLIERS = 0.005f

/** Even a page with few words has this share of its pixels on hard edges. */
private const val EDGES = 0.002f

/**
 * The steepest step between neighbours as a share of the whole contrast: 1 when an edge is one pixel wide, a third when
 * it is spread over three. So neither the light nor the length of the text matters.
 */
internal fun sharpness(frame: GreyFrame): Float {
    val levels = IntArray(LEVELS)
    val steps = IntArray(LEVELS)
    for (y in 0 until frame.height step ROW_STEP) {
        val start = y * frame.width
        var before = frame.at(start)
        for (index in start until start + frame.width) {
            val level = frame.at(index)
            levels[level]++
            steps[abs(level - before)]++
            before = level
        }
    }
    val contrast = levels.exceededBy(OUTLIERS) - levels.exceededBy(1 - OUTLIERS)
    if (contrast < LEAST_CONTRAST) return 0f
    return (steps.exceededBy(EDGES).toFloat() / contrast).coerceAtMost(1f)
}

/**
 * How much the picture changed as a share of how much it varies within itself. Compared are the means of small blocks,
 * in which the grain of a dark picture and a tremble of the hand almost disappear.
 */
internal fun movement(before: FloatArray, now: FloatArray): Float {
    val mean = now.average().toFloat()
    var change = 0f
    var variety = 0f
    for (index in now.indices) {
        change += abs(now[index] - before[index])
        variety += abs(now[index] - mean)
    }
    return change / maxOf(variety, now.size.toFloat())
}

/**
 * About the lux of the place: a camera shows a dim place as bright as a sunny one by gathering light longer. When it is
 * not known how the light was gathered, a dim room is assumed, and then only a really dark picture means darkness.
 */
internal fun lightOf(brightness: Float, exposure: Exposure?): Float {
    val gathered = exposure?.let { it.timeNs / 1e9f * it.sensitivity }?.takeIf { it > 0 } ?: DIM_ROOM
    return LUX * (brightness / (LEVELS - 1)).pow(GAMMA) / gathered
}

/** From brightness as it is stored to the amount of light. */
private const val GAMMA = 2.2f

/** An incident light meter: 250 · 1.8² (the usual opening of a phone lens) for a grey that returns 18 % of the light. */
private const val LUX = 4500f

/** 1/30 s at ISO 400. */
private const val DIM_ROOM = 13f

private fun GreyFrame.at(index: Int): Int = brightness[index].toInt() and 255

/** The highest level that at least [share] of all that is counted reaches. */
private fun IntArray.exceededBy(share: Float): Int {
    val wanted = maxOf(1f, sum() * share)
    var counted = 0
    return indices.reversed().first { level ->
        counted += this[level]
        counted >= wanted
    }
}

private fun blocksOf(frame: GreyFrame): FloatArray {
    val side = maxOf(1, maxOf(frame.width, frame.height) / BLOCKS)
    val columns = frame.width / side
    val rows = frame.height / side
    val sums = IntArray(columns * rows)
    for (y in 0 until rows * side) {
        val start = y * frame.width
        val row = y / side * columns
        for (x in 0 until columns * side) sums[row + x / side] += frame.at(start + x)
    }
    return FloatArray(sums.size) { sums[it].toFloat() / (side * side) }
}
