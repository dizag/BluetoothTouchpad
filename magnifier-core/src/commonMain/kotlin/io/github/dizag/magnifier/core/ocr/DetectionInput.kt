package io.github.dizag.magnifier.core.ocr

/** Prepares a page for the network that finds the lines. */
object DetectionInput {
    /** The long side becomes at most [longest]. The network takes only sides that are multiples of 32. */
    fun of(picture: Picture, longest: Int = 1600): Tensor {
        val scale = minOf(1f, longest.toFloat() / maxOf(picture.width, picture.height))
        return PLANES.of(picture.scaled(side(picture.width * scale), side(picture.height * scale)))
    }

    /** Rounded down, so that nothing is enlarged. */
    private fun side(wanted: Float): Int = maxOf(1, (wanted / STEP).toInt()) * STEP

    private const val STEP = 32
    private val PLANES = BgrPlanes(
        mean = floatArrayOf(0.485f, 0.456f, 0.406f),
        deviation = floatArrayOf(0.229f, 0.224f, 0.225f),
    )
}
