package io.github.dizag.trackpad.skin

import kotlin.math.ceil
import kotlin.math.sqrt

/** Corners, and the lines between them by index. A line shared by two cells is there once. */
class Mesh(val x: FloatArray, val y: FloatArray, val from: IntArray, val to: IntArray)

/** A pattern of cells that covers a pad of the given size. */
fun interface Grid {
    fun mesh(width: Float, height: Float): Mesh
}

private val HEIGHT_OF_SIDE = sqrt(3f) / 2

/** Hexagons with a flat side up and down. */
class HexagonGrid(private val side: Float) : Grid {
    override fun mesh(width: Float, height: Float): Mesh {
        // Places are counted in half sides across and in half cell heights down.
        val builder = MeshBuilder(unitX = side / 2, unitY = side * HEIGHT_OF_SIDE)
        val columns = ceil(width / (1.5f * side)).toInt() + 1
        val rows = ceil(height / (2 * side * HEIGHT_OF_SIDE)).toInt() + 1
        for (column in -1..columns) {
            for (row in -1..rows) {
                builder.hexagon(3 * column, 2 * row + (column and 1))
            }
        }
        return builder.mesh()
    }

    private fun MeshBuilder.hexagon(column: Int, row: Int) {
        val corners = intArrayOf(
            corner(column + 2, row),
            corner(column + 1, row + 1),
            corner(column - 1, row + 1),
            corner(column - 2, row),
            corner(column - 1, row - 1),
            corner(column + 1, row - 1),
        )
        for (i in corners.indices) line(corners[i], corners[(i + 1) % corners.size])
    }
}

/** Triangles in flat rows. */
class TriangleGrid(private val side: Float) : Grid {
    override fun mesh(width: Float, height: Float): Mesh {
        // Places are counted in half sides across and in rows down.
        val builder = MeshBuilder(unitX = side / 2, unitY = side * HEIGHT_OF_SIDE)
        val columns = ceil(width / (side / 2)).toInt() + 2
        val rows = ceil(height / (side * HEIGHT_OF_SIDE)).toInt() + 1
        for (row in -1..rows) {
            for (column in -2..columns) {
                // Corners are at every second place, shifted by one from row to row.
                if ((column + row) and 1 == 0) builder.triangles(column, row)
            }
        }
        return builder.mesh()
    }

    /** The lines from one corner to the right and down, so that each line is made once. */
    private fun MeshBuilder.triangles(column: Int, row: Int) {
        val start = corner(column, row)
        line(start, corner(column + 2, row))
        line(start, corner(column + 1, row + 1))
        line(start, corner(column - 1, row + 1))
    }
}

/**
 * Collects the corners and lines of cells. Corners are known by their place on a lattice of
 * whole numbers, so that neighbouring cells get the same corner without comparing lengths.
 */
private class MeshBuilder(private val unitX: Float, private val unitY: Float) {
    private val corners = HashMap<Pair<Int, Int>, Int>()
    private val x = ArrayList<Float>()
    private val y = ArrayList<Float>()
    private val lines = LinkedHashSet<Pair<Int, Int>>()

    fun corner(column: Int, row: Int): Int = corners.getOrPut(column to row) {
        x.add(column * unitX)
        y.add(row * unitY)
        x.lastIndex
    }

    fun line(a: Int, b: Int) {
        lines.add(minOf(a, b) to maxOf(a, b))
    }

    fun mesh(): Mesh {
        val from = IntArray(lines.size)
        val to = IntArray(lines.size)
        lines.forEachIndexed { i, (a, b) ->
            from[i] = a
            to[i] = b
        }
        return Mesh(x.toFloatArray(), y.toFloatArray(), from, to)
    }
}
