package io.github.dizag.trackpad.core.text

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** Turns recognised speech into the text to type, going on from what is already there. */
class TextComposer(
    /** Whether a full stop that the model put at the very end is typed. */
    private val endsWithFullStop: () -> Boolean = { true },
    private val spokenPunctuation: () -> Boolean,
) : CaretListener {
    /** What the next text owes to what is already there. */
    private data class Position(val capital: Boolean, val space: Boolean)

    private var position = START

    /** The position before the last [compose], while it can be taken back. */
    private var previous: Position? = null

    fun compose(raw: String, spoken: SpokenLanguage): String = when (spoken) {
        SpokenLanguage.BULGARIAN -> composeWords(raw)
        SpokenLanguage.ENGLISH -> composeWritten(EnglishNumbers.inDigits(raw))
        SpokenLanguage.FRENCH -> composeWritten(raw)
    }

    /** The model already gives capitals and marks; only the space before is missing. */
    private fun composeWritten(raw: String): String {
        val written = raw.trim()
        val text = if (endsWithFullStop()) written else written.withoutFullStop()
        if (text.isEmpty()) return ""
        previous = position
        val space = if (position.space) " " else ""
        position = Position(capital = text.last() in SENTENCE_ENDS, space = true)
        return space + text
    }

    /** Three dots are not a full stop. */
    private fun String.withoutFullStop() = if (endsWith("..")) this else removeSuffix(".")

    /** The model gives words in lower case with no marks. */
    private fun composeWords(raw: String): String {
        val words = raw.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""
        previous = position
        val marks = if (spokenPunctuation()) MARKS else emptyList()
        val text = StringBuilder()
        var index = 0
        while (index < words.size) {
            val mark = marks.firstOrNull { it.spokenAt(words, index) }
            if (mark == null) {
                appendWord(text, words[index])
                index++
            } else {
                text.append(mark.sign)
                position = Position(capital = mark.endsSentence, space = mark.sign != '\n')
                index += mark.words.size
            }
        }
        return text.toString()
    }

    override fun caretMoved() {
        position = START
        previous = null
    }

    /** Something else was typed at the caret: the next text goes on after it. */
    fun typedOutside() {
        position = Position(capital = false, space = true)
        previous = null
    }

    /** A space was typed at the caret: the next text brings none, and is a capital only if it was to be. */
    fun spacedOutside() {
        position = position.copy(space = false)
        previous = null
    }

    fun undoLast() {
        position = previous ?: return
        previous = null
    }

    private fun appendWord(text: StringBuilder, word: String) {
        if (position.space) text.append(' ')
        text.append(if (position.capital) word.replaceFirstChar { it.uppercaseChar() } else word)
        position = Position(capital = false, space = true)
    }

    private class Mark(val words: List<String>, val sign: Char, val endsSentence: Boolean = true) {
        fun spokenAt(text: List<String>, index: Int): Boolean =
            index + words.size <= text.size && words.indices.all { text[index + it] == words[it] }
    }

    private companion object {
        val START = Position(capital = true, space = false)
        const val SENTENCE_ENDS = ".?!"
        val MARKS = listOf(
            Mark(listOf("точка"), '.'),
            Mark(listOf("запетая"), ',', endsSentence = false),
            Mark(listOf("въпросителен", "знак"), '?'),
            Mark(listOf("удивителен", "знак"), '!'),
            Mark(listOf("нов", "ред"), '\n'),
        )
    }
}
