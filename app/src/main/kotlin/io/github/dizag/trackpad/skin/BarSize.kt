package io.github.dizag.trackpad.skin

/** The size of a bar of the equaliser, for a height of 0..1. */
class BarSize(private val config: SkinConfig) {
    fun length(height: Float): Float = between(config.barShortest, config.barLongest, height)

    fun thickness(height: Float): Float = between(config.barThinnest, config.barThickest, height)
}
