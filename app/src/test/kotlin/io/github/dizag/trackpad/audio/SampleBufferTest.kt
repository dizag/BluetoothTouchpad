package io.github.dizag.trackpad.audio

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class SampleBufferTest {
    @Test
    fun turnsSixteenBitSamplesIntoMinusOneToOne() {
        val buffer = SampleBuffer()
        buffer.append(shortArrayOf(Short.MIN_VALUE, -16384, 0, 16384, Short.MAX_VALUE), 5)

        assertContentEquals(floatArrayOf(-1f, -0.5f, 0f, 0.5f, 32767 / 32768f), buffer.toFloatArray())
    }

    @Test
    fun takesOnlyTheSamplesThatWereRead() {
        val buffer = SampleBuffer()
        buffer.append(shortArrayOf(16384, 99, 99), 1)

        assertContentEquals(floatArrayOf(0.5f), buffer.toFloatArray())
    }

    @Test
    fun growsAsNeededAndKeepsTheOrder() {
        val buffer = SampleBuffer()
        repeat(1000) { chunk -> buffer.append(ShortArray(320) { chunk.toShort() }, 320) }

        val samples = buffer.toFloatArray()

        assertEquals(320_000, samples.size)
        assertEquals(0f, samples.first())
        assertEquals(999 / 32768f, samples.last())
    }
}
