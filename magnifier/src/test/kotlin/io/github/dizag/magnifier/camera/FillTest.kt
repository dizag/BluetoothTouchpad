package io.github.dizag.magnifier.camera

import kotlin.test.Test
import kotlin.test.assertEquals

class FillTest {
    @Test
    fun aTallScreenCutsTheSides() = assertEquals(Fill(-250, 0, 1500, 2000), Fill.of(1000, 2000, 3, 4))

    @Test
    fun aWideScreenCutsTheTopAndTheBottom() = assertEquals(Fill(0, -250, 2000, 1500), Fill.of(2000, 1000, 4, 3))

    @Test
    fun theSameShapeIsNotCut() = assertEquals(Fill(0, 0, 900, 1200), Fill.of(900, 1200, 1536, 2048))
}
