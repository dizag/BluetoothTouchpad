package io.github.dizag.magnifier.core.text

/** The text of a page as it is shown and read. */
data class PageText(val paragraphs: List<String>) {
    val text: String get() = paragraphs.joinToString("\n")
    val isEmpty: Boolean get() = paragraphs.isEmpty()
}
