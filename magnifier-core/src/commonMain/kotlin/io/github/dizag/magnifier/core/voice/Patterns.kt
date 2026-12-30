package io.github.dizag.magnifier.core.voice

private val spaces = listOf(
    '\t'..'\r', '\u001C'..' ', '\u0085'..'\u0085', '\u00A0'..'\u00A0', '\u1680'..'\u1680', '\u2000'..'\u200A',
    '\u2028'..'\u2029', '\u202F'..'\u202F', '\u205F'..'\u205F', '\u3000'..'\u3000',
)

internal fun Char.isSpace(): Boolean = spaces.any { this in it }

internal fun String.singleSpaced(): String = split(someSpaces).filter { it.isNotEmpty() }.joinToString(" ")

private const val WORD = """\p{L}\p{N}_"""
private val space = spaces.joinToString("") { "${it.first}-${it.last}" }
private val someSpaces = Regex("[$space]+")

/**
 * A regular expression in which `\w`, `\s`, `\d`, `\b` and `$` mean the same on every platform and know Cyrillic. With
 * [anyCase] the letters outside brackets are found in both cases.
 */
internal fun pattern(source: String, anyCase: Boolean = false): Regex = Regex(
    buildString {
        var inBrackets = false
        var at = 0
        while (at < source.length) {
            val character = source[at++]
            when {
                character == '\\' -> append(escaped(source[at++], inBrackets))
                character == '[' -> append(character).also { inBrackets = true }
                character == ']' -> append(character).also { inBrackets = false }
                inBrackets -> append(character)
                character == '$' -> append("""(?=\n?(?![\s\S]))""")
                anyCase && character.isLetter() -> append("[${character.lowercase()}${character.uppercase()}]")
                else -> append(character)
            }
        }
    },
)

private fun escaped(letter: Char, inBrackets: Boolean): String = when (letter) {
    'w' -> if (inBrackets) WORD else "[$WORD]"
    's' -> if (inBrackets) space else "[$space]"
    'd' -> """\p{Nd}"""
    'b' -> "(?:(?<=[$WORD])(?![$WORD])|(?<![$WORD])(?=[$WORD]))"
    else -> "\\$letter"
}

/** Any of the [words], of which the longer are tried first. */
internal fun anyOf(words: Collection<String>): String =
    words.sortedByDescending { it.length }.joinToString("|") { it.replace(special) { sign -> "\\${sign.value}" } }

private val special = Regex("[.$]")
