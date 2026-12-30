package io.github.dizag.magnifier.core.voice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoundShapeTest {
    @Test
    fun eachFrameBelongsToOneSound() = assertContentEquals(
        floatArrayOf(
            1f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f,
        ),
        SoundShape.alignment(intArrayOf(2, 1, 1)),
    )

    @Test
    fun silenceStaysSilenceWithoutAPause() {
        val finished = SoundShape.finish(FloatArray(2450), pause = 1f)
        assertEquals(2400, finished.size)
        assertTrue(finished.all { it == 0f })
    }

    @Test
    fun aWaveShorterThanWhatIsCutOffIsEmpty() = assertEquals(0, SoundShape.finish(FloatArray(30), pause = 1f).size)
}
