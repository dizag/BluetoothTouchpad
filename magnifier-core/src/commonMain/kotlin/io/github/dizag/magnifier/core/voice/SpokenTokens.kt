package io.github.dizag.magnifier.core.voice

internal enum class TokenKind { BULGARIAN, LATIN, PUNCTUATION, SPACE }

internal class SpokenToken(val kind: TokenKind, val text: String)

private const val PUNCTUATION = ".,!?;:-—…\"'()"
private val samePunctuation = listOf("„“”«»" to '"', "‘’" to '\'', "–" to '—', "‐‑" to '-')
    .flatMap { (signs, same) -> signs.map { it to same } }.toMap()

private const val LATIN = """A-Za-z\u00C0-\u024F"""
private const val IN_ENGLISH = 1
private const val BULGARIAN_WORD = 2
private const val LATIN_WORD = 3
private const val NUMBER_WORD = 4
private val token = pattern(
    """\[[eE][nN]\]([\s\S]*?)\[/[eE][nN]\]""" +
        """|([+\u0400-\u04FF][+\u0400-\u04FF\u0300\u0301]*)""" +
        """|([$LATIN][$LATIN\u0300-\u036F]*(?:['’][A-Za-z]+)*)""" +
        """|(\d+)|\s+|[\s\S]""",
)

/** Cuts a normalised text into words, punctuation and spaces. What the voice has no sound for is a space. */
internal fun spokenTokens(text: String): List<SpokenToken> = token.findAll(text).flatMap { match ->
    val groups = match.groups
    when {
        groups[IN_ENGLISH] != null -> englishTokens(match.groupValues[IN_ENGLISH])
        groups[BULGARIAN_WORD] != null -> listOf(SpokenToken(TokenKind.BULGARIAN, match.value))
        groups[LATIN_WORD] != null -> listOf(SpokenToken(TokenKind.LATIN, match.value))
        groups[NUMBER_WORD] != null -> spokenTokens(numberName(match.value))
        else -> listOf(signToken(match.value))
    }
}.toList()

/** In a part marked as English everything that is a word is Latin. */
private fun englishTokens(text: String) = token.findAll(text).map { match ->
    if ((BULGARIAN_WORD..NUMBER_WORD).any { match.groups[it] != null }) {
        SpokenToken(TokenKind.LATIN, match.value)
    } else {
        signToken(match.value)
    }
}.toList()

private fun signToken(sign: String): SpokenToken {
    val same = sign.singleOrNull()?.let { samePunctuation[it] ?: it }
    return if (same != null && same in PUNCTUATION) {
        SpokenToken(TokenKind.PUNCTUATION, same.toString())
    } else {
        SpokenToken(TokenKind.SPACE, " ")
    }
}

private const val LONGEST_WHOLE_NUMBER = 4

/** A number left inside a word, as in "12А". A long one is said digit by digit. */
private fun numberName(digits: String): String {
    val number = digitsIn(digits).dropWhile { it == 0 }
    return if (number.size > LONGEST_WHOLE_NUMBER) {
        number.joinToString(" ") { digitName(it) }
    } else {
        cardinal(numberIn(digits))
    }
}
