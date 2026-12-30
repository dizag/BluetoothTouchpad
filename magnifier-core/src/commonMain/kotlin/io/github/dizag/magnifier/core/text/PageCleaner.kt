package io.github.dizag.magnifier.core.text

/**
 * Turns recognised lines, in reading order, into paragraphs of whole words. A line that [breaks] keeps apart is a
 * paragraph too. The text of the first lines of a page
 * stays the start of the text of all of them, apart from a sentence still unfinished, so it can be read while the
 * rest is recognised.
 */
class PageCleaner(private val fixer: WordFixer, private val breaks: LineBreaks) {
    fun clean(lines: List<PageLine>): PageText = PageText(paragraphs(lines).map { fixWords(it) })

    /** An unsure line gives no text. */
    private fun paragraphs(lines: List<PageLine>): List<String> {
        val paragraphs = mutableListOf<String>()
        var below: SpaceBelow? = null
        var lineDropped = false
        for (line in lines) {
            val text = line.text.trim()
            if (line.confidence < MIN_CONFIDENCE || text.isEmpty()) {
                if (below != null && !below.isNoise(line)) {
                    below.reach(line)
                    lineDropped = true
                }
                continue
            }
            below?.reach(line)
            if (below == null || below.isParagraphBreak || breaks.mustStay(paragraphs.last(), text)) {
                paragraphs.add(text)
            } else {
                paragraphs[paragraphs.lastIndex] = joined(paragraphs.last(), text, lineDropped)
            }
            below = SpaceBelow(line)
            lineDropped = false
        }
        return paragraphs
    }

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

        val CHUNK = Regex("""\S+""")
    }
}
