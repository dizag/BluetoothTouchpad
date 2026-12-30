package io.github.dizag.magnifier.ocr

import kotlin.test.Test
import kotlin.test.assertEquals

class PicturesTest {
    @Test
    fun aBigPhotoIsMadeSmallerByItsLongSide() {
        assertEquals(0.8f, shrinking(4000, 3000, longest = 3200))
        assertEquals(0.8f, shrinking(1800, 4000, longest = 3200))
    }

    @Test
    fun aSmallPhotoIsNotMadeBigger() {
        assertEquals(1f, shrinking(3200, 2400, longest = 3200))
        assertEquals(1f, shrinking(640, 480, longest = 3200))
    }
}
