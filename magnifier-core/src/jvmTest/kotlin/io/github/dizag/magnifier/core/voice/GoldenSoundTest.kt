package io.github.dizag.magnifier.core.voice

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The work around the voice model is that of the original. The data is written by `tools/sound-golden.mjs`. */
class GoldenSoundTest {
    private val cases = GoldenVoice.table("sound.tsv").groupBy({ it.first }, { it.second.split("|") })

    @Test
    fun soundsAreHeldAsLong() = cases.getValue("frames").forEach { (ids, durations, frames) ->
        val held = SoundShape.frames(
            durations.numbers().map(Double::toFloat).toFloatArray(),
            ids.numbers().map(Double::toLong).toLongArray(),
            GoldenVoice.data.symbols,
        )
        assertContentEquals(frames.numbers().map(Double::toInt).toIntArray(), held)
    }

    @Test
    fun wavesAreFinishedTheSame() = cases.getValue("wave").forEach { (blocks, pause, length, shown) ->
        val finished = SoundShape.finish(noise(blocks), pause.toFloat())
        assertEquals(length.toInt(), finished.size, blocks)
        shown.numbers().forEachIndexed { index, expected ->
            val difference = abs(finished[index * EVERY] - expected)
            assertTrue(difference < 1e-6, "$difference at ${index * EVERY} of $blocks")
        }
    }

    private fun String.numbers() = split(" ").map(String::toDouble)

    /** The noise that the script made up: blocks with a level each, and how many neighbours are averaged. */
    private fun noise(blocks: String): FloatArray {
        val shapes = blocks.split(" ").map { it.split("x") }.map { (level, width) -> level.toDouble() to width.toInt() }
        val last = ArrayDeque(List(16) { 0L })
        var seed = 1L
        return FloatArray(shapes.size * BLOCK) {
            val (level, width) = shapes[it / BLOCK]
            seed = seed * 48271 % 2147483647
            last.addFirst(seed % 2001 - 1000)
            last.removeLast()
            (last.take(width).sum().toDouble() / width / 1000 * level).toFloat()
        }
    }

    private companion object {
        const val BLOCK = 240
        const val EVERY = 37
    }
}
