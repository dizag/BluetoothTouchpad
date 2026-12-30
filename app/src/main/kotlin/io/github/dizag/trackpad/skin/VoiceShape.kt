package io.github.dizag.trackpad.skin

import kotlin.math.min

/**
 * How large the voice is drawn: as large as fits in [width] by [height]. All its lengths are to be
 * multiplied by [scale], which is at most 1. [padInset] is kept free at the edges.
 */
class VoiceShape(width: Float, height: Float, config: SkinConfig, padInset: Float) {
    val scale: Float

    init {
        val reach = config.ringRadius + config.ringSwell + config.barLongest + config.glowRoom
        scale = ((min(width, height) / 2 - padInset) / reach).coerceIn(0f, 1f)
    }
}
