package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineFinderTest {
    private val finder = LineFinder()

    private fun found(mask: Mask) = finder.find(mask).single()

    @Test
    fun findsTwoStraightLines() {
        val lines = finder.find(maskOf(400, 200, straight(200f, 50f, 300f, 10f), straight(150f, 120f, 200f, 20f)))
            .sortedBy { it.centreY }
        assertEquals(2, lines.size)
        val (first, second) = lines
        // Each side grows by length * height * 1.5 / (2 * (length + height)).
        assertEquals(200f, first.centreX, 0.01f)
        assertEquals(50f, first.centreY, 0.01f)
        assertEquals(300f + 2 * 7.258f, first.length, 0.01f)
        assertEquals(10f + 2 * 7.258f, first.height, 0.01f)
        assertEquals(0f, first.angle, 1e-5f)
        assertEquals(200f + 2 * 13.636f, second.length, 0.01f)
        assertEquals(20f + 2 * 13.636f, second.height, 0.01f)
    }

    @Test
    fun anglesWithinOneDegree() {
        for (length in listOf(80f, 300f)) {
            for (degrees in -20..20) {
                val line = found(maskOf(400, 300, straight(200f, 150f, length, 12f, radians(degrees))))
                assertEquals(radians(degrees), line.angle, radians(1), "$length long at $degrees degrees")
            }
        }
    }

    @Test
    fun curveFollowsAnArcWithinOnePixel() {
        for (degrees in listOf(0, 8)) assertFollows(bent(arc(-25f), degrees))
    }

    @Test
    fun curveFollowsAPageThatFallsIntoTheSpine() {
        assertFollows(bent(LineCurve(floatArrayOf(0f, 0f, 0f, 0f, 40f))))
    }

    private fun bent(curve: LineCurve, degrees: Int = 0) =
        straight(300f, 150f, length = 500f, height = 14f, angle = radians(degrees)).copy(curve = curve)

    private fun assertFollows(drawn: LineBox) {
        val line = found(maskOf(600, 300, drawn))
        for (x in 60..540 step 24) {
            assertEquals(middleAt(drawn, x.toFloat()), middleAt(line, x.toFloat()), 1f, "at $x")
        }
    }

    /** Where the middle of [line] crosses the column [x]. */
    private fun middleAt(line: LineBox, x: Float): Float {
        fun place(step: Int) = (step / 5000f).let { part ->
            val along = (part - 0.5f) * line.length
            line.xAt(along, line.curve.offsetAt(part)) to line.yAt(along, line.curve.offsetAt(part))
        }
        return (0..5000).map(::place).minBy { abs(it.first - x) }.second
    }

    @Test
    fun aBendDoesNotMakeALineHigher() {
        val level = found(maskOf(600, 300, bent(arc(0f))))
        assertEquals(level.height, found(maskOf(600, 300, bent(arc(-25f)))).height, 4f)
    }

    @Test
    fun aShortLineIsStraight() {
        val line = found(maskOf(200, 200, straight(100f, 100f, 60f, 20f).copy(curve = arc(4f))))
        assertEquals(line.curve.offsetAt(0.5f), line.curve.offsetAt(0f))
    }

    @Test
    fun aTallLetterIsNotTurnedOnItsSide() {
        val line = found(maskOf(100, 100, straight(50f, 50f, length = 8f, height = 24f)))
        assertEquals(0f, line.angle, 1e-5f)
        assertTrue(line.height > line.length)
    }

    @Test
    fun aRoundLetterStaysLevel() {
        for ((wide, high) in listOf(12 to 12, 14 to 18, 20 to 16, 9 to 15, 30 to 18)) {
            val line = found(
                Mask(60, 60, FloatArray(3600) {
                    val x = (it % 60 - 30.3f) / wide * 2
                    val y = (it / 60 - 29.8f) / high * 2
                    if (x * x + y * y <= 1) 0.9f else 0f
                }),
            )
            assertEquals(0f, line.angle, radians(6), "$wide by $high")
        }
    }

    @Test
    fun weakRegionIsDropped() {
        val line = straight(100f, 50f, 100f, 10f)
        assertEquals(0, finder.find(maskOf(200, 100, line, score = 0.59f)).size)
        assertEquals(1, finder.find(maskOf(200, 100, line, score = 0.61f)).size)
    }

    @Test
    fun aSpeckIsDropped() {
        assertEquals(0, finder.find(maskOf(100, 100, straight(50.5f, 50.5f, 19f, 1f))).size)
        assertEquals(1, finder.find(maskOf(100, 100, straight(50f, 50.5f, 20f, 1f))).size)
    }

    @Test
    fun aPointAtTheThresholdBelongsToNoLine() {
        val mask = maskOf(200, 100, straight(100f, 50f, 100f, 10f), score = 0.3f)
        assertEquals(0, LineFinder(minScore = 0f).find(mask).size)
    }

    @Test
    fun emptyMaskGivesNothing() {
        assertEquals(emptyList(), finder.find(maskOf(64, 32)))
    }

    @Test
    fun lineAtTheEdgeStaysInside() {
        val first = found(maskOf(200, 100, straight(60f, 5f, 120f, 10f)))
        assertEquals(0f, first.centreX - first.length / 2, 0.01f)
        assertEquals(0f, first.centreY - first.height / 2, 0.01f)
        assertEquals(120f + 6.923f, first.centreX + first.length / 2, 0.01f)
        assertEquals(10f + 6.923f, first.centreY + first.height / 2, 0.01f)

        val last = found(maskOf(200, 100, straight(140f, 95f, 120f, 10f)))
        assertEquals(200f, last.centreX + last.length / 2, 0.01f)
        assertEquals(100f, last.centreY + last.height / 2, 0.01f)
        assertEquals(80f - 6.923f, last.centreX - last.length / 2, 0.01f)
        assertEquals(90f - 6.923f, last.centreY - last.height / 2, 0.01f)
    }

    @Test
    fun aStreakAcrossThePictureIsDropped() {
        assertEquals(0, finder.find(maskOf(1600, 64, straight(800f, 30.5f, 1600f, 1f))).size)
        assertEquals(0, finder.find(maskOf(1600, 64, straight(800f, 30f, 1600f, 2f))).size)
    }

    @Test
    fun aLongLineOfSmallPrintIsKept() {
        // 1600 points for the long side of a sheet, and print of 6 points: the text is 11 high, its mark 4 or 5.
        for (height in 4..5) assertEquals(1, finder.find(maskOf(1600, 64, straight(800f, 30f, 1560f, height.toFloat()))).size)
    }

    @Test
    fun aShortWordShowsItsSlant() {
        for (length in listOf(30f, 40f, 60f)) for (half in -10..10) {
            val line = found(maskOf(200, 200, straight(100.3f, 100.2f, length, 10f, radians(half / 2f))))
            // Points are whole, so its ends can be told to about half a point.
            assertEquals(radians(half / 2f), line.angle, 0.6f / length, "$length long at ${half / 2f} degrees")
        }
    }
}
