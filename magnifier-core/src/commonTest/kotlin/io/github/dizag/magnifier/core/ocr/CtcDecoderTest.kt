package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CtcDecoderTest {
    private val decoder = CtcDecoder(listOf("а", "б"))

    /** At each step the class with its score; the others share nothing. */
    private fun decode(vararg steps: Pair<Int, Float>): ReadLine {
        val values = FloatArray(steps.size * 4)
        steps.forEachIndexed { step, (found, score) -> values[step * 4 + found] = score }
        return decoder.decode(Tensor(listOf(1, steps.size, 4), values))
    }

    @Test
    fun repeatedLettersNeedABlankBetween() {
        assertEquals("аб", decode(1 to 0.9f, 1 to 0.9f, 2 to 0.9f).text)
        assertEquals("аа", decode(1 to 0.9f, 0 to 0.9f, 1 to 0.9f).text)
    }

    @Test
    fun confidenceIsTheMeanOfTheKeptSteps() {
        assertEquals(0.7f, decode(1 to 0.8f, 1 to 0.1f, 0 to 0.99f, 2 to 0.6f).confidence, 1e-6f)
    }

    @Test
    fun lastClassIsASpace() {
        assertEquals("а б", decode(1 to 0.9f, 3 to 0.9f, 2 to 0.9f).text)
    }

    @Test
    fun allBlankIsEmptyWithZero() {
        assertEquals(ReadLine("", 0f), decode(0 to 0.9f, 0 to 0.9f))
    }

    @Test
    fun aNetworkForOtherCharactersIsRefused() {
        for (classes in listOf(3, 5)) {
            assertFailsWith<IllegalArgumentException> {
                decoder.decode(Tensor(listOf(1, 1, classes), FloatArray(classes)))
            }
        }
    }
}
