package io.github.dizag.magnifier.core.voice

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val BLOCK = SoundShape.RATE / 100
private const val FEWEST_BLOCKS = 3

/** What is louder than this share of the peak is not silence. */
private const val LOUD_SHARE = 0.01

/** 60 ms of the silence around the voice stay, for a soft sound may be in them. */
private const val KEPT = SoundShape.RATE * 60 / 1000

/** Cuts the silence at both ends and puts [pause] seconds after it. A wave without a voice stays as it is. */
internal fun withPause(wave: FloatArray, pause: Float): FloatArray {
    val loud = loudBlocks(wave)
    if (loud.isEmpty()) return wave
    val start = max(0, loud.first() * BLOCK - KEPT)
    val end = min(wave.size, (loud.last() + 1) * BLOCK + KEPT)
    return wave.copyOfRange(start, end).copyOf(end - start + (SoundShape.RATE * pause).roundToInt())
}

private fun loudBlocks(wave: FloatArray): List<Int> {
    val count = wave.size / BLOCK
    if (count < FEWEST_BLOCKS) return emptyList()
    val limit = LOUD_SHARE * wave.maxOf { abs(it) }
    val power = DoubleArray(count) { block ->
        (block * BLOCK until (block + 1) * BLOCK).sumOf { wave[it].toDouble() * wave[it] } / BLOCK
    }
    return power.indices.filter { block ->
        val around = (power.getOrElse(block - 1) { 0.0 } + power.getOrElse(block + 1) { 0.0 }) / 2
        sqrt((power[block] + around) / 2) > limit
    }
}
