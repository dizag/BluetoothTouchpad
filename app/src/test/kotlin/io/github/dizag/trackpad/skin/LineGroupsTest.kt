package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class LineGroupsTest {
    private val x = floatArrayOf(0f, 1f, 2f)
    private val y = floatArrayOf(10f, 11f, 12f)
    private val mesh = Mesh(x, y, from = intArrayOf(0, 1, 0), to = intArrayOf(1, 2, 2))
    private val groups = LineGroups(mesh, glows = 8, sights = 4)

    private fun points(group: Int) =
        groups.points.copyOfRange(groups.start(group), groups.start(group) + groups.count(group))

    @Test
    fun atRestAllLinesAreInTheFirstGroup() {
        groups.sort(x, y, FloatArray(3), FloatArray(3))

        assertContentEquals(floatArrayOf(0f, 10f, 1f, 11f, 1f, 11f, 2f, 12f, 0f, 10f, 2f, 12f), points(0))
        for (group in 1 until groups.size) assertEquals(0, groups.count(group))
    }

    @Test
    fun aLineIsAsLitAsItsEndsOnAverage() {
        groups.sort(x, y, floatArrayOf(1f, 1f, 1 / 7f), FloatArray(3))

        assertContentEquals(floatArrayOf(0f, 10f, 1f, 11f), points(7 * 4))
        assertContentEquals(floatArrayOf(1f, 11f, 2f, 12f, 0f, 10f, 2f, 12f), points(4 * 4))
    }

    @Test
    fun theLinesFollowTheMovedCorners() {
        groups.sort(x, y, FloatArray(3), FloatArray(3))
        groups.sort(floatArrayOf(5f, 6f, 7f), y, FloatArray(3), FloatArray(3))

        assertContentEquals(floatArrayOf(5f, 10f, 6f, 11f), points(0).copyOf(4))
    }

    @Test
    fun linesEquallyLitButSeenDifferentlyAreApart() {
        groups.sort(x, y, FloatArray(3), floatArrayOf(1f, 1f, 1 / 3f))

        assertContentEquals(floatArrayOf(0f, 10f, 1f, 11f), points(3))
        assertContentEquals(floatArrayOf(1f, 11f, 2f, 12f, 0f, 10f, 2f, 12f), points(2))
    }

    @Test
    fun glowAndSightGoFromNoneToFull() {
        assertEquals(0f to 0f, groups.glow(0) to groups.sight(0))
        assertEquals(0f to 1f, groups.glow(3) to groups.sight(3))
        assertEquals(1f to 0f, groups.glow(28) to groups.sight(28))
        assertEquals(1f to 1f, groups.glow(31) to groups.sight(31))
    }
}
