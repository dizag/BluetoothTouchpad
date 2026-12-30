package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class BarSizeTest {
    @Test
    fun barsGrowInLengthAndThickness() {
        val size = BarSize(SkinConfig())
        assertEquals(2f, size.length(0f), 0.001f)
        assertEquals(80f, size.length(1f), 0.001f)
        assertEquals(1.3f, size.thickness(0f), 0.001f)
        assertEquals(2.8f, size.thickness(1f), 0.001f)
    }
}
