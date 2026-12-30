package io.github.dizag.magnifier.core.text

/**
 * Turns recognised lines, in reading order, into paragraphs of whole words. The text of the first lines of a page
 * stays the start of the text of all of them, apart from a sentence still unfinished, so it can be read while the
 * rest is recognised.
 */
class PageCleaner(private val fixer: WordFixer) {
    fun clean(lines: List<PageLine>): PageText = PageText(paragraphs(lines).map { fixWords(it) })

    /**
     * An unsure line gives no text but still fills its place on the page, so gaps are measured from it too.
     * A new column starts above the line before it, so it is no gap.
     */
    private fun paragraphs(lines: List<PageLine>): List<String> {
        val paragraphs = mutableListOf<String>()
        var previous: PageLine? = null
        var gapSeen = false
        var lineDropped = false
        for (line in lines) {
            if (previous != null && isGap(previous, line)) gapSeen = true
            previous = line
            val text = line.text.trim()
            if (line.confidence < MIN_CONFIDENCE || text.isEmpty()) {
                lineDropped = true
                continue
            }
            if (gapSeen || paragraphs.isEmpty()) {
                paragraphs.add(text)
            } else {
                paragraphs[paragraphs.lastIndex] = joined(paragraphs.last(), text, lineDropped)
            }
            gapSeen = false
            lineDropped = false
        }
        return paragraphs
    }

    private fun isGap(above: PageLine, below: PageLine): Boolean =
        below.top - above.bottom > PARAGRAPH_GAP * (above.bottom - above.top)

    /** After a dropped line the other half of a split word is missing, so nothing is glued to the first. */
    private fun joined(text: String, next: String, lineDropped: Boolean): String =
        if (!lineDropped && splitsAWord(text, next)) text.dropLast(1) + next else "$text $next"

    private fun splitsAWord(text: String, next: String): Boolean =
        text.endsWith('-') && text.getOrNull(text.length - 2)?.isLetter() == true && next.first().isLowerCase()

    /**
     * A word reaches from the first to the last letter or digit between two spaces; the marks around it stay.
     * One that still ends in a hyphen is only a part of a word and is not corrected.
     */
    private fun fixWords(text: String): String =
        CHUNK.replace(text) { match ->
            val chunk = match.value
            val word = chunk.trim { !it.isLetterOrDigit() }
            if (word.isEmpty() || chunk.endsWith('-')) chunk else chunk.replaceFirst(word, fixer.fix(word))
        }

    private companion object {
        const val MIN_CONFIDENCE = 0.5f

        /** In heights of a line. */
        const val PARAGRAPH_GAP = 0.8f

        val CHUNK = Regex("""\S+""")
    }
}
