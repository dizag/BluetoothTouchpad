package io.github.dizag.trackpad.skin

import kotlin.math.roundToInt

/**
 * The lines of [mesh] sorted by how lit they are, so that each of the [groups] is drawn with one
 * call. [sort] allocates nothing, as it runs for every frame.
 */
internal class LineGroups(private val mesh: Mesh, private val groups: Int) {
    /** x and y of both ends of each line, group after group. */
    val points = FloatArray(FLOATS_PER_LINE * mesh.from.size)

    private val groupOf = IntArray(mesh.from.size)
    private val starts = IntArray(groups + 1)

    /** Where the next line of each group goes while sorting. */
    private val next = IntArray(groups)

    /** Takes the places of the corners and their glow, 0..1. */
    fun sort(x: FloatArray, y: FloatArray, glow: FloatArray) {
        starts.fill(0)
        for (line in groupOf.indices) {
            val lit = (glow[mesh.from[line]] + glow[mesh.to[line]]) / 2
            val group = (lit * (groups - 1)).roundToInt()
            groupOf[line] = group
            starts[group + 1] += FLOATS_PER_LINE
        }
        for (group in 0 until groups) {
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

    /** How lit [group] is, 0..1. */
    fun light(group: Int): Float = group / (groups - 1f)

    private companion object {
        const val FLOATS_PER_LINE = 4
    }
}
