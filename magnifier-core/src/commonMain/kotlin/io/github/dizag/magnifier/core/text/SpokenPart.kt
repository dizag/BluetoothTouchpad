package io.github.dizag.magnifier.core.text

/** Gives out a growing text once, in complete sentences. */
class SpokenPart {
    private var given = 0

    /**
     * What of [text] is newly complete, or "". [text] starts with all that was given out before. The marks of lines
     * left out at its end wait for more text or for the [last]: how many they are may still change.
     */
    fun next(text: String, last: Boolean): String {
        val end = if (last) text.length else minOf(lastSentenceEnd(text), text.endBeforeLastMarks())
        if (end <= given) return ""
        val part = text.substring(given, end).trim()
        given = end
        return part
    }

    private fun lastSentenceEnd(text: String): Int =
        SENTENCE_END.findAll(text, given).lastOrNull()?.let { it.range.last + 1 } ?: given

    private companion object {
        /** French sets "»" off with a space, which may be a no-break or a narrow one. */
        const val SPACED_GUILLEMET = "[ \u00A0\u202F]»"

        const val CLOSING = "(?:[)\\]\"'»“”’]|$SPACED_GUILLEMET)*"

        /** A full stop before a digit is taken for an abbreviation, as in "макс. 4 г". */
        const val MARK = "(?:[!?…]|\\.(?!$CLOSING\\s+\\d))"

        /** More text, which is not the "»" of the sentence that is ending. */
        const val MORE_TEXT = "(?=\\s+(?![\\s\u00A0\u202F»])\\S)"

        /** A mark with its closing marks and more text; or the end of a paragraph that another one follows. */
        val SENTENCE_END = Regex("$MARK$CLOSING$MORE_TEXT|(?=\\n\\s*\\S)")
    }
}
