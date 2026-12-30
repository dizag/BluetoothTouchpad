package io.github.dizag.magnifier.core.text

/**
 * Turns recognised lines, in reading order, into paragraphs of whole words. A line that [breaks] keeps apart is a
 * paragraph too, and a line that could not be read is marked with [LEFT_OUT]. The text of the first lines of a page
 * stays the start of the text of all of them, apart from a sentence still unfinished, so it can be read while the
 * rest is recognised.
 */
class PageCleaner(private val fixer: WordFixer, private val breaks: LineBreaks) {
    fun clean(lines: List<PageLine>): PageText {
        val sure = lines.firstOrNull { it.isSure } ?: return PageText(emptyList())
        val paragraphs = Paragraphs()
        var below = SpaceBelow(measure = sure, lowest = lines.first().top)
        var linesLeftOut = 0
        for (line in lines) {
            if (!line.isSure && below.isNoise(line)) continue
            paragraphs.add(if (line.isSure) line.text.trim() else LEFT_OUT, below.isGapBefore(line))
            if (line.isSure) below = SpaceBelow(measure = line, lowest = line.bottom) else linesLeftOut++
        }
        return PageText(paragraphs.texts.map(::fixWords), linesLeftOut)
    }

    /** Any other line has text that is not to be believed, or none. */
    private val PageLine.isSure: Boolean get() = confidence >= MIN_CONFIDENCE && text.isNotBlank()

    private inner class Paragraphs {
        val texts = mutableListOf<String>()

        fun add(line: String, isAfterGap: Boolean) {
            val last = texts.lastOrNull()
            when {
                last == null || isAfterGap || breaks.mustStay(last, line) -> texts += line
                line == LEFT_OUT && last.endsWith(LEFT_OUT) -> Unit
                else -> texts[texts.lastIndex] = joined(last, line)
            }
        }
    }

    private fun joined(text: String, next: String): String =
        if (splitsAWord(text, next)) text.dropLast(1) + next else "$text $next"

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
