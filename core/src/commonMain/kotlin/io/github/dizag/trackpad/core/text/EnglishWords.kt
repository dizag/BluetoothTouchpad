package io.github.dizag.trackpad.core.text

/** The words of a [text] in lower case, and where they are in it. */
internal class EnglishWords(private val text: String) {
    private val found = WORD.findAll(text).toList()
    private val words = found.map { it.value.lowercase() }

    val size: Int get() = words.size

    /** Null past the end. */
    operator fun get(index: Int): String? = words.getOrNull(index)

    fun startOf(index: Int): Int = found[index].range.first

    fun endOf(index: Int): Int = found[index].range.last + 1

    /** Whether only spaces or a hyphen part the word at [index] from the one before it. */
    fun followsOn(index: Int): Boolean =
        index in 1..<size && text.substring(endOf(index - 1), startOf(index)).let { it.isBlank() || it == "-" }

    /** Whether a hyphen or an apostrophe ties the word at [index] to what comes after it. */
    fun isTiedAfter(index: Int): Boolean =
        text.getOrNull(endOf(index)) in TIES && text.getOrNull(endOf(index) + 1)?.isLetter() == true

    private companion object {
        // Digits are taken along, so that a text with some in it is not taken for one of number words only.
        val WORD = Regex("[\\p{L}0-9]+")
        const val TIES = "-'’"
    }
}

private operator fun String.contains(char: Char?): Boolean = char != null && indexOf(char) >= 0
