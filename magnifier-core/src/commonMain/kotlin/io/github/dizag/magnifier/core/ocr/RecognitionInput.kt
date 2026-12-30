package io.github.dizag.magnifier.core.ocr

/** Prepares a line, cut out by [LineCutter], for the network that reads it. */
object RecognitionInput {
    fun of(strip: Picture): Tensor = PLANES.of(strip, width = maxOf(strip.width, MIN_WIDTH))

    private const val MIN_WIDTH = 320

    /** Colours from -1 to 1. */
    private val PLANES = FloatArray(3) { 0.5f }.let { BgrPlanes(mean = it, deviation = it) }
}
