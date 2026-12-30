package io.github.dizag.trackpad.core.typing

private val FRACTIONS = mapOf(
    '¼' to "1/4", '½' to "1/2", '¾' to "3/4",
    '⅓' to "1/3", '⅔' to "2/3",
    '⅛' to "1/8", '⅜' to "3/8", '⅝' to "5/8", '⅞' to "7/8",
    '⅕' to "1/5", '⅖' to "2/5", '⅗' to "3/5", '⅘' to "4/5",
    '⅙' to "1/6", '⅚' to "5/6",
)

/** What a printer sets and no keyboard has a key for. */
private val MARKS: Map<Char, String> = buildMap {
    for (dash in "\u2010\u2011\u2012\u2013\u2014\u2212") put(dash, "-")
    for (quote in "„“”«»") put(quote, "\"")
    for (space in listOf('\t', '\u00A0', '\u202F') + ('\u2000'..'\u200A')) put(space, " ")
    put('\u2044', "/")
    put('…', "...")
    put('×', "x")
}

private const val BULLET = '•'

/**
 * The text with the fractions and typographic marks of a printed page written in plain ones, so that
 * they are typed rather than skipped.
 */
internal fun String.withPlainMarks(): String {
    val plain = StringBuilder()
    var atLineStart = true
    for (char in this) {
        val fraction = FRACTIONS[char]
        when {
            fraction != null -> {
                // "1½" is one and a half, not eleven halves.
                if (plain.lastOrNull()?.isDigit() == true) plain.append(' ')
                plain.append(fraction)
            }
            char == BULLET && atLineStart -> plain.append('-')
            else -> plain.append(MARKS[char] ?: char.toString())
        }
        atLineStart = char == '\n' || atLineStart && plain.last() == ' '
    }
    return plain.toString()
}
