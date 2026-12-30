package io.github.dizag.magnifier.core.text

/** Gives out a growing text once, in complete sentences. */
class SpokenPart {
    private var given = 0

    /** What of [text] is newly complete, or "". [text] starts with all that was given out before. */
    fun next(text: String, last: Boolean): String {
        val end = if (last) text.length else SENTENCE_END.findAll(text, given).lastOrNull()?.let { it.range.last + 1 }
        if (end == null || end <= given) return ""
        val part = text.substring(given, end).trim()
        given = end
        return part
    }

    private companion object {
        /**
         * A mark with its closing marks, then space, then more text; or the end of a paragraph that another one
         * follows. A mark inside a number has no space after it.
         */
        val SENTENCE_END = Regex("""[.!?…][)\]"'»“”’]*(?=\s+\S)|(?=\n\s*\S)""")
    }
}
