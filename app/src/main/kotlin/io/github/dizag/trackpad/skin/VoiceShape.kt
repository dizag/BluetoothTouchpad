package io.github.dizag.trackpad.skin

import kotlin.math.min

/**
 * The sizes of the equaliser. It is drawn as large as fits in [width] by [height]: all its
 * lengths, those given here too, are to be multiplied by [scale], which is at most 1.
 */
class VoiceShape(width: Float, height: Float, private val config: SkinConfig) {
    val scale: Float

    init {
        val reach = config.ringRadius + config.ringSwell + config.barLongest + config.glowRoom
        scale = ((min(width, height) / 2 - config.padInset) / reach).coerceIn(0f, 1f)
    }

    /** Length of a bar of the given height, 0..1. */
    fun barLength(height: Float): Float = between(config.barShortest, config.barLongest, height)

    fun barThickness(height: Float): Float = between(config.barThinnest, config.barThickest, height)

    private fun between(least: Float, most: Float, share: Float) = least + (most - least) * share
}
