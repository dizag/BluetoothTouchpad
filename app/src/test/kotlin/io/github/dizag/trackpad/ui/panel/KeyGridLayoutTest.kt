package io.github.dizag.trackpad.ui.panel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyGridLayoutTest {
    private val rows = listOf(
        KeyRow(listOf(KeySpec(1, "a"), KeySpec(2, "b", weight = 3f))),
        KeyRow(listOf(KeySpec(3, "c"), KeySpec(4, "d")), height = 3f),
    )
    private val rects = keyRects(rows, width = 400f, height = 200f, gap = 4f)

    @Test
    fun widthsAndHeightsFollowTheWeights() {
        assertEquals(
            listOf(
                KeyRect(1, 2f, 2f, 98f, 48f),
                KeyRect(2, 102f, 2f, 398f, 48f),
                KeyRect(3, 2f, 52f, 198f, 198f),
                KeyRect(4, 202f, 52f, 398f, 198f),
            ),
            rects,
        )
    }

    @Test
    fun aKeyMayReachDownBesideAShorterRow() {
        val tall = listOf(
            KeyRow(listOf(KeySpec(1, "a"), KeySpec(2, "tall", weight = 3f, rows = 2))),
            KeyRow(listOf(KeySpec(3, "b")), height = 2f, width = 4f),
            KeyRow(listOf(KeySpec(4, "c"))),
        )
        assertEquals(
            listOf(
                KeyRect(1, 2f, 2f, 98f, 48f),
                KeyRect(2, 102f, 2f, 398f, 148f),
                KeyRect(3, 2f, 52f, 98f, 148f),
                KeyRect(4, 2f, 152f, 398f, 198f),
            ),
            keyRects(tall, width = 400f, height = 200f, gap = 4f),
        )
    }

    @Test
    fun aPointFindsItsKeyAndTheGapFindsNone() {
        assertEquals(1, rects.keyAt(50f, 20f))
        assertEquals(4, rects.keyAt(300f, 100f))
        assertNull(rects.keyAt(100f, 20f))
        assertNull(rects.keyAt(50f, 50f))
        assertNull(rects.keyAt(-1f, 20f))
    }

    @Test
    fun withoutAGapEveryPointUpToTheEdgesHasAKey() {
        val cells = keyRects(rows, width = 400f, height = 200f, gap = 0f)
        assertEquals(1, cells.keyAt(0f, 0f))
        assertEquals(1, cells.keyAt(99f, 49f))
        assertEquals(2, cells.keyAt(100f, 49f))
        assertEquals(3, cells.keyAt(0f, 199f))
        assertEquals(4, cells.keyAt(399f, 50f))
    }
}
