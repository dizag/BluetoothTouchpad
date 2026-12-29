package io.github.dizag.trackpad.core.text

import io.github.dizag.trackpad.core.CaretListener

/** Turns recognised speech (lower case, no marks) into the text to type. */
class TextComposer(private val spokenPunctuation: () -> Boolean) : CaretListener {
    /** What the next text owes to what is already there. */
    private data class Position(val capital: Boolean, val space: Boolean)

    private var position = START

    /** The position before the last [compose], while it can be taken back. */
    private var previous: Position? = null

    fun compose(raw: String): String {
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
        val MARKS = listOf(
            Mark(listOf("точка"), '.'),
            Mark(listOf("запетая"), ',', endsSentence = false),
            Mark(listOf("въпросителен", "знак"), '?'),
            Mark(listOf("удивителен", "знак"), '!'),
            Mark(listOf("нов", "ред"), '\n'),
        )
    }
}
