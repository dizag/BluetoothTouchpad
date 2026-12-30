package io.github.dizag.magnifier.core.voice

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round

/** What is done with the numbers of the voice model, before and after it makes the wave. As in the original. */
object SoundShape {
    /** Samples in a second. */
    const val RATE = 24_000

    /** The first sound is the silence with which the model begins. */
    private const val LONGEST_START = 4

    /** The decoder ends with a click. */
    private const val CLICK = 50

    /** Makes the voice as loud as the others of the original. */
    private val gain = 10.0.pow(5.1 / 20)
    private const val HIGHEST_PEAK = 0.97
    private const val MARKS = ".,!?;:—…\"'«»“”–()"

    /**
     * For how many frames each sound is held. The durations are rounded on their sum, so that the errors do not add up,
     * and a space between two words, where there is no mark, does not become a pause.
     */
    fun frames(durations: FloatArray, ids: LongArray, symbols: List<String>): IntArray {
        val marks = MARKS.map { symbols.indexOf("$it").toLong() }.toSet()
        val space = symbols.indexOf(" ").toLong()
        var sum = 0.0
        var before = 0
        val frames = IntArray(ids.size) {
            sum += durations[it]
            val now = round(sum).toInt()
            max(1, now - before).also { before = now }
        }
        frames[0] = frames[0].coerceAtMost(LONGEST_START)
        for (at in 1..ids.lastIndex) {
            val isBetweenWords = ids[at] == space && ids[at - 1] !in marks && ids.getOrNull(at + 1) !in marks
            if (isBetweenWords) frames[at] = 1
        }
        return frames
    }

    /** A row for each sound and a column for each frame, with 1 where the frame is of the sound. */
    fun alignment(frames: IntArray): FloatArray {
        val columns = frames.sum()
        val table = FloatArray(frames.size * columns)
        var column = 0
        frames.forEachIndexed { row, count -> repeat(count) { table[row * columns + column++] = 1f } }
        return table
    }

    /** The [wave] of the decoder as it is heard, with [pause] seconds of silence after it. */
    fun finish(wave: FloatArray, pause: Float): FloatArray {
        val loud = levelled(softerHiss(wave))
        return withPause(loud.copyOf(max(0, loud.size - CLICK)), pause)
    }

    private fun levelled(wave: FloatArray): FloatArray {
        val peak = wave.maxOfOrNull { abs(it * gain) } ?: 0.0
        val scale = if (peak > HIGHEST_PEAK) gain * HIGHEST_PEAK / peak else gain
        return FloatArray(wave.size) { (wave[it] * scale).toFloat() }
    }
}
