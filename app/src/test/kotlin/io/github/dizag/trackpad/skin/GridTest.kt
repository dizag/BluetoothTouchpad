package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WIDTH = 300f
private const val HEIGHT = 400f
private const val INSIDE = 40f

class GridTest {
    private val config = SkinConfig()
    private val triangleSide = config.cell * config.triangleScale
    private val hexagons = HexagonGrid(config.cell).mesh(WIDTH, HEIGHT)
    private val triangles = TriangleGrid(triangleSide).mesh(WIDTH, HEIGHT)

    @Test
    fun neighbouringCellsShareTheirLines() {
        assertShared(hexagons, linesAtACorner = 3)
        assertShared(triangles, linesAtACorner = 6)
    }

    @Test
    fun everyLineHasTheSideOfTheCell() {
        assertSides(hexagons, 14f)
        assertSides(triangles, 26.6f)
    }

    @Test
    fun aHexagonHasAFlatSideUp() {
        val ends = hexagons.from.indices.map { hexagons.from[it] to hexagons.to[it] }
        assertTrue(ends.any { (a, b) -> abs(hexagons.y[a] - hexagons.y[b]) < 0.1f })
        assertTrue(ends.none { (a, b) -> abs(hexagons.x[a] - hexagons.x[b]) < 0.1f })
    }

    @Test
    fun theGridCoversTheWholePad() {
        for (mesh in listOf(hexagons, triangles)) {
            assertTrue(mesh.x.min() <= 0f && mesh.x.max() >= WIDTH)
            assertTrue(mesh.y.min() <= 0f && mesh.y.max() >= HEIGHT)
        }
    }

    private fun assertShared(mesh: Mesh, linesAtACorner: Int) {
        val pairs = mesh.from.indices.map { setOf(mesh.from[it], mesh.to[it]) }
        assertEquals(pairs.size, pairs.toSet().size)
        // Two corners in one place would be two lines that only look like one.
        val places = mesh.x.indices.map { Math.round(mesh.x[it] * 10) to Math.round(mesh.y[it] * 10) }
        assertEquals(places.size, places.toSet().size)
        val inside = mesh.x.indices.filter {
            mesh.x[it] in INSIDE..WIDTH - INSIDE && mesh.y[it] in INSIDE..HEIGHT - INSIDE
        }
        assertTrue(inside.isNotEmpty())
        for (corner in inside) {
            assertEquals(linesAtACorner, pairs.count { corner in it })
        }
    }

    private fun assertSides(mesh: Mesh, side: Float) {
        for (line in mesh.from.indices) {
            val a = mesh.from[line]
            val b = mesh.to[line]
            assertEquals(side, hypot(mesh.x[a] - mesh.x[b], mesh.y[a] - mesh.y[b]), 0.1f)
        }
    }
}
