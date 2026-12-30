package io.github.dizag.magnifier.core.voice

/** A whole number in a pattern, in which the thousands may be apart. */
internal const val NUMBER = """\d{1,3}(?:[ \u00A0]\d{3})+|\d+"""

/** The value of a number, in which there may be spaces. It stops at [TOO_LARGE_NUMBER]. */
internal fun numberIn(text: String): Long = digitsIn(text.filterNot { it == ' ' || it == '\u00A0' })
    .fold(0L) { number, digit -> (number * 10 + digit).coerceAtMost(TOO_LARGE_NUMBER) }

/** The values of digits of any script. */
internal fun digitsIn(text: String): List<Int> =
    text.indices.filterNot { text[it].isHighSurrogate() }.map { digitAt(text, it) }

/** Kotlin does not know the digits of two characters. Their value is how far they are from the zero of their kind. */
private fun digitAt(text: String, at: Int): Int {
    val digit = text[at]
    if (!digit.isLowSurrogate()) return digit.digitToInt()
    var first = digit
    while (anyDigit.matches("${text[at - 1]}${first - 1}")) first--
    return (digit - first) % 10
}

private val anyDigit = pattern("""\d""")

/** Digits in which the zeros at the front are said too: those after a decimal point and those of a phone. */
internal fun withLeadingZeros(digits: String): String {
    val rest = digits.trimStart('0')
    val zeros = List(digits.length - rest.length) { digitName(0) }
    return (if (rest.isEmpty()) zeros else zeros + cardinal(numberIn(rest))).joinToString(" ")
}

internal fun withPoint(whole: String, fraction: String): String =
    "${cardinal(numberIn(whole))} цяло и ${withLeadingZeros(fraction)}"

/** Whether the mark in "7.250" parts the thousands and is not a decimal point. */
internal fun partsThousands(whole: String, mark: String, fraction: String): Boolean =
    mark == "." && fraction.length == 3 && whole.length <= 3 && !whole.startsWith("0")
