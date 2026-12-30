package io.github.dizag.magnifier.core.voice

/**
 * A part of a whole.
 *
 * @property sign its only character
 * @property beforeNoun how it is said together with what it is a part of
 * @property alone how it is said by itself and after a whole number
 */
internal class Fraction(
    sign: Char,
    private val over: Int,
    private val under: Int,
    val beforeNoun: String,
    val alone: String = beforeNoun,
) {
    /** Its sign or its numbers with a line between them, in a pattern. */
    val written = """$sign|(?<!\d)$over$SAME_LINE[/\u2044]$SAME_LINE$under"""

    val value: Double get() = over.toDouble() / under
}

private val fractions = listOf(
    Fraction('½', 1, 2, "половин", "половина"),
    Fraction('¼', 1, 4, "четвърт"),
    Fraction('¾', 3, 4, "три четвърти"),
    Fraction('⅓', 1, 3, "една трета"),
    Fraction('⅔', 2, 3, "две трети"),
    Fraction('⅛', 1, 8, "една осма"),
    Fraction('⅜', 3, 8, "три осми"),
    Fraction('⅝', 5, 8, "пет осми"),
    Fraction('⅞', 7, 8, "седем осми"),
    Fraction('⅕', 1, 5, "една пета"),
    Fraction('⅖', 2, 5, "две пети"),
    Fraction('⅗', 3, 5, "три пети"),
    Fraction('⅘', 4, 5, "четири пети"),
    Fraction('⅙', 1, 6, "една шеста"),
    Fraction('⅚', 5, 6, "пет шести"),
)

/** Any known fraction in a pattern. What goes on after it is a date or another number. */
internal val fractionPattern = """(?:${fractions.joinToString("|") { it.written }})(?!\d|[.,/]\d)"""

private val atEnd = fractions.map { it to pattern("(?:${it.written})$") }

/** The fraction with which a number ends, if any. */
internal fun fractionIn(number: String): Fraction? =
    atEnd.firstOrNull { (_, ending) -> ending.containsMatchIn(number) }?.first
