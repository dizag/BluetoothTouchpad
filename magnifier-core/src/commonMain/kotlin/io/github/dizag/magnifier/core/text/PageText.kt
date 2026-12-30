package io.github.dizag.magnifier.core.text

/**
 * The text of a page as it is shown and read.
 *
 * @property linesLeftOut how many lines could not be read; [LEFT_OUT] stands in their place
 */
data class PageText(val paragraphs: List<String>, val linesLeftOut: Int = 0) {
    val text: String get() = paragraphs.joinToString("\n")
    val isEmpty: Boolean get() = paragraphs.isEmpty()
}
