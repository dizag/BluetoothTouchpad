package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class ShadesTest {
    private val shades = Shades(SkinConfig())

    @Test
    fun shadesGoFromQuietThroughMiddleToLoud() {
        assertEquals(0xFF1E4260.toInt(), shades.of(0f))
        assertEquals(0xFF7DD3FC.toInt(), shades.of(0.5f))
        assertEquals(0xFFF0FAFF.toInt(), shades.of(1f))
        assertEquals(0xFF243648.toInt(), shades.grid(0f))
        assertEquals(0xFF7DD3FC.toInt(), shades.grid(1f))
    }

    @Test
    fun betweenTwoShadesEachPartIsMixed() {
        // A quarter is half way from quiet to middle.
        assertEquals(0xFF4E8BAE.toInt(), shades.of(0.25f))
    }

    @Test
    fun valuesOutsideAreHeldInside() {
        assertEquals(shades.of(0f), shades.of(-1f))
        assertEquals(shades.of(1f), shades.of(2f))
        assertEquals(shades.grid(0f), shades.grid(-1f))
        assertEquals(shades.grid(1f), shades.grid(2f))
    }
}
