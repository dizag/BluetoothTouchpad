package io.github.dizag.trackpad.skin

import kotlin.math.roundToInt

/** The colours of the skin, as opaque ARGB. */
class Shades(private val config: SkinConfig) {
    /** From quiet through middle to loud, for a loudness of 0..1. */
    fun of(loudness: Float): Int {
        val twice = 2 * loudness.coerceIn(0f, 1f)
        return if (twice < 1) {
            mix(config.quietColor, config.middleColor, twice)
        } else {
            mix(config.middleColor, config.loudColor, twice - 1)
        }
    }

    /** A line of the grid, from at rest to lit, for a glow of 0..1. */
    fun grid(glow: Float): Int = mix(config.gridColor, config.middleColor, glow.coerceIn(0f, 1f))

    private fun mix(from: Int, to: Int, share: Float): Int {
        var mixed = 0xFF shl 24
        for (shift in 0..16 step 8) {
            val part = from shr shift and 0xFF
            mixed = mixed or ((part + ((to shr shift and 0xFF) - part) * share).roundToInt() shl shift)
        }
        return mixed
    }
}
