package io.github.dizag.magnifier.core.voice

private const val UNKNOWN = "[UNK]"
private const val BEGIN = "[CLS]"
private const val END = "[SEP]"
private const val LONGEST_WORD = 100
private const val MOST_PIECES = 255

/**
 * A piece of a text by its number in the vocabulary.
 *
 * @property at where it begins, or null for the pieces of the model itself
 */
internal class TextPiece(val number: Int, val at: Int?)

private class Letter(val text: Char, val at: Int)

/** Cuts a text into the pieces that the stress model knows. */
internal class StressTokenizer(pieces: List<String>) {
    private val numbers = pieces.withIndex().associate { (number, piece) -> piece to number }

    fun pieces(text: String): List<TextPiece> {
        val pieces = listOf(TextPiece(numbers.getValue(BEGIN), null)) + words(text).flatMap(::piecesOf)
        return pieces.take(MOST_PIECES) + TextPiece(numbers.getValue(END), null)
    }

    private fun piecesOf(word: List<Letter>): List<TextPiece> {
        val unknown = listOf(TextPiece(numbers.getValue(UNKNOWN), word.first().at))
        if (word.size > LONGEST_WORD) return unknown
        val letters = word.map { it.text }.toCharArray().concatToString()
        return buildList {
            var start = 0
            while (start < letters.length) {
                val prefix = if (start == 0) "" else PIECE_INSIDE_WORD
                val end = (letters.length downTo start + 1)
                    .firstOrNull { prefix + letters.substring(start, it) in numbers }
                    ?: return unknown
                add(TextPiece(numbers.getValue(prefix + letters.substring(start, end)), word[start].at))
                start = end
            }
        }
    }
}

private val sign = pattern("""[\p{P}+<=>^|~`$]""")

/** The words between the spaces, with the marks of the letters apart. Each sign is a word of its own. */
private fun words(text: String): List<List<Letter>> {
    val words = mutableListOf<MutableList<Letter>>()
    var isInside = false
    text.forEachIndexed { at, character ->
        for (part in decomposed(character.toString())) {
            val isSign = sign.matches(part.toString())
            if (!part.isSpace()) {
                if (!isInside || isSign) words += mutableListOf<Letter>()
                words.last() += Letter(part, at)
            }
            isInside = !isSign && !part.isSpace()
        }
    }
    return words
}
