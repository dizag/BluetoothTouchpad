package io.github.dizag.trackpad.skin

import kotlin.math.roundToInt

/**
 * The lines of [mesh] sorted by how much they glow, in [glows] steps, and how clearly they are
 * seen, in [sights] steps, so that each group is drawn with one call. [sort] allocates nothing, as it runs for every frame.
 */
internal class LineGroups(private val mesh: Mesh, private val glows: Int, private val sights: Int) {
    /** How many groups there are. */
    val size = glows * sights

    /** x and y of both ends of each line, group after group. */
    val points = FloatArray(FLOATS_PER_LINE * mesh.from.size)

    private val groupOf = IntArray(mesh.from.size)
    private val starts = IntArray(size + 1)

    /** Where the next line of each group goes while sorting. */
    private val next = IntArray(size)

    /** Takes the places of the corners, their glow and how clearly they are seen, both 0..1. */
    fun sort(x: FloatArray, y: FloatArray, glow: FloatArray, sight: FloatArray) {
        starts.fill(0)
        for (line in groupOf.indices) {
            val group = stepOf(glow, line, glows) * sights + stepOf(sight, line, sights)
            groupOf[line] = group
            starts[group + 1] += FLOATS_PER_LINE
        }
        for (group in 0 until size) {
            next[group] = starts[group]
            starts[group + 1] += starts[group]
        }
        for (line in groupOf.indices) {
            val at = next[groupOf[line]]
            next[groupOf[line]] = at + FLOATS_PER_LINE
            points[at] = x[mesh.from[line]]
            points[at + 1] = y[mesh.from[line]]
            points[at + 2] = x[mesh.to[line]]
            points[at + 3] = y[mesh.to[line]]
        }
    }

    /** Index in [points] of the first number of [group]. */
    fun start(group: Int): Int = starts[group]

    /** How many of the [points] are of [group]. */
    fun count(group: Int): Int = starts[group + 1] - starts[group]

    /** How much [group] glows, 0..1. */
    fun glow(group: Int): Float = group / sights / (glows - 1f)

    /** How clearly [group] is seen, 0..1. */
    fun sight(group: Int): Float = group % sights / (sights - 1f)

    /** The average of both ends of [line], as one of [steps]. */
    private fun stepOf(values: FloatArray, line: Int, steps: Int): Int =
        ((values[mesh.from[line]] + values[mesh.to[line]]) / 2 * (steps - 1)).roundToInt()

    private companion object {
        const val FLOATS_PER_LINE = 4
    }
}
