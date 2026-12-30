package io.github.dizag.magnifier.core.voice

/** From so many digits on a number has no name: it is at least [TOO_LARGE_NUMBER]. */
private const val DIGITS_WITHOUT_NAME = 13

/** Digits after which there is a breath. */
private const val BREATH = 3

private const val LONG_NUMBER = """(?<!\d)(?:\d{1,3}(?:[ \u00A0]\d{3}){4,}|\d{$DIGITS_WITHOUT_NAME,})"""

/**
 * A number without a name, such as that of a barcode, is read digit by digit. The original gives up on it, and with it
 * on the whole text.
 */
internal val longNumbers: TextRule = PatternRule(LONG_NUMBER) { found ->
    val digits = digitsIn(found.whole.filterNot { it.isSpace() })
        .chunked(BREATH) { three -> three.joinToString(" ") { digitName(it) } }
    val left = if (found.before.lastOrNull()?.isSpace() == false) " " else ""
    val right = if (found.after.firstOrNull()?.isLetterOrDigit() == true) " " else ""
    digits.joinToString(", ", left, right)
}
