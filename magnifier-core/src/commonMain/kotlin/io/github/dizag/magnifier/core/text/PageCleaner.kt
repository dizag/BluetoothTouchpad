package io.github.dizag.magnifier.core.text

/**
 * Turns recognised lines, in reading order, into paragraphs of whole words. The text of the first lines of a page
 * stays the start of the text of all of them, apart from a sentence still unfinished, so it can be read while the
 * rest is recognised.
 */
class PageCleaner(private val fixer: WordFixer) {
    fun clean(lines: List<PageLine>): PageText {
        val sure = lines.filter { it.confidence >= MIN_CONFIDENCE && it.text.isNotBlank() }
        return PageText(paragraphs(sure).map { fixWords(joined(it)) })
    }

    /** A new column starts above the line before it, so it is no gap. */
    private fun paragraphs(lines: List<PageLine>): List<List<String>> {
        val paragraphs = mutableListOf<MutableList<String>>()
        var previous: PageLine? = null
        for (line in lines) {
            val above = previous
            if (above == null || line.top - above.bottom > PARAGRAPH_GAP * (above.bottom - above.top)) {
                paragraphs.add(mutableListOf())
            }
            paragraphs.last().add(line.text.trim())
            previous = line
        }
        return paragraphs
    }

    private fun joined(lines: List<String>): String =
        lines.reduce { text, next ->
            if (splitsAWord(text, next)) text.dropLast(1) + next else "$text $next"
        }

    private fun splitsAWord(text: String, next: String): Boolean =
        text.endsWith('-') && text.getOrNull(text.length - 2)?.isLetter() == true && next.first().isLowerCase()

    /** A word reaches from the first to the last letter or digit between two spaces; the marks around it stay. */
    private fun fixWords(text: String): String =
        CHUNK.replace(text) { match ->
            val chunk = match.value
            val word = chunk.trim { !it.isLetterOrDigit() }
            if (word.isEmpty()) chunk else chunk.replaceFirst(word, fixer.fix(word))
        }

    private companion object {
        const val MIN_CONFIDENCE = 0.5f

        /** In heights of a line. */
        const val PARAGRAPH_GAP = 0.8f

        val CHUNK = Regex("""\S+""")
    }
}
