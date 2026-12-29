package io.github.dizag.trackpad.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SilenceAroundTest {
    private val sound = floatArrayOf(1f, 2f)

    private fun SilenceAround.heard() = addTo(sound).toList()

    @Test
    fun silenceGoesBeforeAndAfter() =
        assertEquals(listOf(0f, 1f, 2f, 0f, 0f), SilenceAround(before = 1, after = 2).heard())

    @Test
    fun aShortRecordingIsFilledAtTheEnd() =
        assertEquals(listOf(1f, 2f, 0f, 0f), SilenceAround(shortest = 4).heard())

    @Test
    fun aRecordingLongEnoughIsLeftAlone() = assertSame(sound, SilenceAround(shortest = 2).addTo(sound))
}
