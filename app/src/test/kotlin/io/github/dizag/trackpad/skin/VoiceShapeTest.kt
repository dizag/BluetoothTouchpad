package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val INSET = 6f

class VoiceShapeTest {
    private val config = SkinConfig()

    @Test
    fun itFitsASmallPad() {
        assertEquals(1f, VoiceShape(360f, 640f, config, INSET).scale)
        val wide = VoiceShape(640f, 250f, config, INSET)
        assertEquals(119f, 160f * wide.scale, 0.001f)
        assertEquals(wide.scale, VoiceShape(250f, 640f, config, INSET).scale)
    }

    @Test
    fun aPadSmallerThanItsInsetGivesNoSize() {
        assertTrue(VoiceShape(0f, 0f, config, INSET).scale == 0f)
    }
}
