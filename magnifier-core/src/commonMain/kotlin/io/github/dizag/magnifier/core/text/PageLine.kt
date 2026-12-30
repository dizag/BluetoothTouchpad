package io.github.dizag.magnifier.core.text

/** One recognised line with its place on the photo, so that paragraphs can be told apart. */
data class PageLine(
    val text: String,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    internal val height: Float get() = bottom - top

    /** Any other line has text that is not to be believed, or none. */
    internal val isSure: Boolean get() = confidence >= MIN_CONFIDENCE && text.isNotBlank()

    private companion object {
        const val MIN_CONFIDENCE = 0.5f
    }
}
