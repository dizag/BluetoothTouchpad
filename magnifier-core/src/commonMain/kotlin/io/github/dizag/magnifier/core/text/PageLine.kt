package io.github.dizag.magnifier.core.text

/** One recognised line with its place on the photo, so that paragraphs can be told apart. */
data class PageLine(
    val text: String,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)
