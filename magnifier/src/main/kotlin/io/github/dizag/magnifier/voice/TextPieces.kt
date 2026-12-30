package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.text.SpokenPart

/** Cuts a text that is too long to be said at once where a pause is heard least. */
internal object TextPieces {
    /** Pieces of at most [longest] characters. Only the white space between them is left out. */
    fun of(text: String, longest: Int): List<String> = buildList {
        var rest = text.trim()
        while (rest.length > longest) {
            val piece = firstOf(rest, longest)
            add(piece)
            rest = rest.drop(piece.length).trimStart()
        }
        if (rest.isNotEmpty()) add(rest)
    }

    /**
     * As many whole sentences as fit, or as many whole words, or as many characters. A sentence is seen to end by the
     * space and the character after it, hence the two more.
     */
    private fun firstOf(text: String, longest: Int): String =
        SpokenPart().next(text.take(longest + 2), last = false)
            .ifEmpty { wordsOf(text.take(longest + 1)) }
            .ifEmpty { text.take(wholeCharacters(text, longest)) }

    /** What is before the last space, which itself may be one character too far. */
    private fun wordsOf(text: String): String =
        text.take(text.indexOfLast { it.isWhitespace() }.coerceAtLeast(0)).trimEnd()

    /** The two halves of one character stay together. */
    private fun wholeCharacters(text: String, longest: Int): Int =
        if (longest > 1 && text[longest - 1].isHighSurrogate()) longest - 1 else longest
}
