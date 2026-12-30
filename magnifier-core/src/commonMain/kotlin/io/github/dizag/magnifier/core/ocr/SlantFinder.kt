package io.github.dizag.magnifier.core.ocr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * Finds the slant of a page in two steps: the marks that show a slant say what it is, each as surely as it is long, and
 * within what they leave open the lines beside one another are made to meet. Without such marks all is left open.
 */
internal class SlantFinder private constructor(private val lines: List<LineBox>) {
    private val centreX = lines.map { it.centreX }.average().toFloat()
    private val centreY = lines.map { it.centreY }.average().toFloat()

    /** Half of the way from the first line to the last, at least a point. */
    private val reach = maxOf((lines.maxOf { it.centreY } - lines.minOf { it.centreY }) / 2, 1f)

    /** What the marks say, and by how much the slant and the fan may differ from it. */
    private class Shown(val rows: RowSlant, val slantDoubt: Float, val fanDoubt: Float)

    private class Guess(val rows: RowSlant, val fit: Float)

    private fun find(): PageSlant {
        val guesses = guesses(shown())
        val best = guesses.maxBy { it.fit }
        val likely = guesses.filter { it !== best && it.fit >= best.fit * (1 - NEARLY) - ONE_ROW }
        return PageSlant(level(best.rows), likely.map { level(it.rows) })
    }

    private fun level(rows: RowSlant) = PageLevel(centreX, centreY, rows)

    /** The least squares of the angles. The place of a row depends on the slant, so it is found in a few rounds. */
    private fun shown(): Shown {
        val votes = votes()
        if (votes.isEmpty()) return Shown(RowSlant(0f), MOST_TILTED, USUAL_FAN / reach)
        val weights = votes.map { (it.length / it.height).let { long -> long * long } }
        val angle = mean(votes.map { it.angle }, weights)
        var result = Shown(RowSlant(angle), ANGLE_ERROR / sqrt(weights.average().toFloat()), 0f)
        repeat(ROUNDS) {
            val places = level(result.rows).let { page -> votes.map { page.row(it) } }
            val row = mean(places, weights)
            val away = places.map { it - row }
            // Few short words could show a fan by chance, and words in one row show none: an even slant is the first
            // guess, held to the more the less the marks spread over the reach of the page.
            val steady = sum(away, away, weights) / votes.size + square(ANGLE_ERROR * reach / USUAL_FAN)
            val fan = sum(away, votes.map { it.angle }, weights) / votes.size / steady
            result = Shown(RowSlant(angle, fan, row), result.slantDoubt, ANGLE_ERROR / sqrt(steady))
        }
        return result
    }

    /** The lines long enough to show a slant, without what is no print, such as a stroke across the page. */
    private fun votes(): List<LineBox> {
        val long = lines.filter { it.length >= SHOWS_SLANT * it.height }
        if (long.isEmpty()) return long
        val usual = long.map { it.angle }.median()
        return long.filter { abs(it.angle - usual) <= MOST_APART }
    }

    /** The slants that [shown] leaves open, and how well lines beside one another meet at each. */
    private fun guesses(shown: Shown): List<Guess> {
        val height = lines.map { it.height }.median()
        val width = lines.maxOf { it.centreX } - lines.minOf { it.centreX }
        val slants = steps(shown.slantDoubt * width / height)
        val fans = steps(shown.fanDoubt * reach * width / height)
        return slants.flatMap { slant -> fans.map { fan -> slant to fan } }
            .filter { (slant, fan) -> slant * slant + fan * fan <= 1.001f }
            .map { (slant, fan) ->
                val rows = shown.rows.copy(
                    slant = shown.rows.slant + slant * shown.slantDoubt,
                    fan = shown.rows.fan + fan * shown.fanDoubt,
                )
                Guess(rows, meeting(rows) - (slant * slant + fan * fan) * lines.size * LIKELY)
            }
    }

    /** Parts from -1 to 1 so close that a line moves by a small part of its height; [heights] is how far it can. */
    private fun steps(heights: Float): List<Float> {
        val count = ceil(heights * STEPS_IN_HEIGHT).toInt().coerceAtMost(MOST_STEPS)
        return if (count == 0) listOf(0f) else (-count..count).map { it.toFloat() / count }
    }

    /** The number of lines with another in the same row, each counted by how well they meet. */
    private fun meeting(rows: RowSlant): Float {
        val page = level(rows)
        val middles = FloatArray(lines.size) { page.row(lines[it]) }
        val alongs = FloatArray(lines.size) { page.along(lines[it]) }
        var sum = 0f
        for (one in lines.indices) {
            var best = 0f
            for (other in lines.indices) {
                if (abs(alongs[one] - alongs[other]) < (lines[one].length + lines[other].length) / 2) continue
                val apart = abs(middles[one] - middles[other]) * 4 / (lines[one].height + lines[other].height)
                best = maxOf(best, 1 - apart)
            }
            sum += best
        }
        return sum
    }

    private fun mean(values: List<Float>, weights: List<Float>): Float =
        values.indices.map { values[it] * weights[it] }.sum() / weights.sum()

    private fun sum(first: List<Float>, second: List<Float>, weights: List<Float>): Float =
        weights.indices.map { first[it] * second[it] * weights[it] }.sum()

    private fun square(value: Float): Float = value * value

    companion object {
        fun of(lines: List<LineBox>): PageSlant = SlantFinder(lines).find()

        private fun radians(degrees: Double): Float = (degrees * PI / 180).toFloat()

        /** A line this many times as long as high shows its slant. */
        private const val SHOWS_SLANT = 1.5f

        /** By how much the angle of a line may be wrong, times its length by its height: a mark is made of points. */
        private val ANGLE_ERROR = radians(2.3)

        /** By how much the first and the last row usually differ from the middle one. */
        private val USUAL_FAN = radians(5.0)
        private const val ROUNDS = 6

        /** No line of print differs more from the others. */
        private val MOST_APART = radians(10.0)

        /**
         * The most that is tried when no mark shows a slant. Rows can slant more: a page turned sideways and leaning
         * forward at once does it even when the phone is held straight.
         */
        private val MOST_TILTED = radians(5.0)

        private const val STEPS_IN_HEIGHT = 6
        private const val MOST_STEPS = 20

        /** How much of the meeting is given up to stay with what the marks show. */
        private const val LIKELY = 0.1f

        /** Another slant is nearly as likely when it fits less well by this part and by one row, which a slide costs. */
        private const val NEARLY = 0.1f
        private const val ONE_ROW = 2.5f
    }
}
