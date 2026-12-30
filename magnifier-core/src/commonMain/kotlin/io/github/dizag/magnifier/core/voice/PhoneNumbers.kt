package io.github.dizag.magnifier.core.voice

private const val BETWEEN = """[ \u00A0\-/]"""
private val between = pattern(BETWEEN)
private const val FEWEST_DIGITS = 8

/** A phone number is said by its groups, with the zeros. */
internal val phoneNumbers = PatternRule(
    """(?<![\w+])(\+359|0\d{1,3})((?:$BETWEEN\d{2,4}){1,4})(?![\w])|(?<![\w+])(0[89]\d{8})(?!\w)""",
) { found ->
    val mobile = found[3]
    val groups = if (mobile.isEmpty()) {
        listOf(found[1]) + found[2].drop(1).split(between)
    } else {
        listOf(mobile.take(4), mobile.substring(4, 7), mobile.drop(7))
    }
    if (mobile.isEmpty() && groups.filterNot { it.startsWith("+") }.sumOf { it.length } < FEWEST_DIGITS) {
        found.whole
    } else {
        groups.joinToString(", ") {
            if (it.startsWith("+")) "плюс ${cardinal(numberIn(it.drop(1)))}" else withLeadingZeros(it)
        }
    }
}
