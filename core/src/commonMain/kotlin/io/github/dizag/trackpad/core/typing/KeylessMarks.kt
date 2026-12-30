package io.github.dizag.trackpad.core.typing

/** A page has it in the place of the lines that could not be read. */
private const val LEFT_OUT = "[...]"
private const val DOTS = "..."

private const val BRACKETS = "()[]{}"

/** After a mark of these, or before one, a comma would be one mark too many. */
private const val PARTING = ",;:!?-"

/** What says the same between two amounts. The apostrophe is that of the thousands: "1'200". */
private val BETWEEN_AMOUNTS = mapOf('*' to "х", '~' to "-", '\'' to " ", '’' to " ")

private val amountAtEnd = Regex("""\d *(?:\p{L}{1,4}\.?){0,2} *$""")

/**
 * The text with other marks for those that [keys] has none for, where their loss would change an amount: "1 (200 г)"
 * is not "1 200 г", and "2~3" is not 23. Any other mark is left, to be skipped and told.
 */
internal fun String.withKeyedMarks(keys: ComputerKeys): String {
    val languages = piecesOf(this).flatMap { piece -> piece.text.map { piece.language } }
    return KeylessMarks(this) { this[it] == '\n' || keys.has(this[it], languages[it]) }.replaced()
}

/** Goes once through [text]; [hasKey] is asked with a place in it. */
private class KeylessMarks(private val text: String, private val hasKey: (index: Int) -> Boolean) {
    private val result = StringBuilder()

    /** What will be seen of [result] in the line it has come to. */
    private val line = StringBuilder()
    private var next = 0

    fun replaced(): String {
        while (next < text.length) {
            val char = text[next]
            when {
                hasKey(next) -> put(char.toString())
                text.startsWith(LEFT_OUT, next) -> {
                    put(DOTS)
                    next += LEFT_OUT.length - 1
                }
                char in BRACKETS -> partAtBracket()
                isBeforeNumber() && char in BETWEEN_AMOUNTS && amountAtEnd.containsMatchIn(line) ->
                    put(BETWEEN_AMOUNTS.getValue(char))
                isBeforeNumber() && lastSeen()?.isDigit() == true -> {
                    partWith(", ")
                    leave(char)
                }
                else -> leave(char)
            }
            next++
        }
        return result.toString()
    }

    private fun put(seen: String) {
        result.append(seen)
        if (seen == "\n") line.clear() else line.append(seen)
    }

    /** A skipped mark between two spaces leaves one of them. */
    private fun leave(char: Char) {
        result.append(char)
        if (line.endsWith(' ')) skipSpaces()
    }

    private fun partAtBracket() {
        val before = lastSeen()
        val after = nextIndex { text[it] !in BRACKETS }?.let(text::get)
        when {
            before == null -> skipSpaces()
            after == null || after == '.' || after in PARTING -> Unit
            before in PARTING || before == '.' && !endsShortWord(after) -> {
                if (!line.endsWith(' ')) put(" ")
                skipSpaces()
            }
            else -> partWith(", ")
        }
    }

    /** "к.ч. (200 г)" goes on after its full stop; a sentence ends with one, and so does the number of a step. */
    private fun endsShortWord(after: Char): Boolean =
        line.trimEnd().dropLast(1).lastOrNull()?.isLetter() == true && !after.isUpperCase()

    private fun partWith(mark: String) {
        for (written in listOf(result, line)) {
            while (written.endsWith(' ')) written.setLength(written.length - 1)
        }
        put(mark)
        skipSpaces()
    }

    private fun skipSpaces() {
        while (text.getOrNull(next + 1) == ' ') next++
    }

    private fun lastSeen(): Char? = line.lastOrNull { it != ' ' }

    private fun isBeforeNumber(): Boolean = nextIndex(hasKey)?.let { text[it].isDigit() } == true

    /** The next place in the line that is no space and is [wanted]. */
    private inline fun nextIndex(wanted: (Int) -> Boolean): Int? {
        for (index in next + 1 until text.length) {
            if (text[index] == '\n') return null
            if (text[index] != ' ' && wanted(index)) return index
        }
        return null
    }
}
