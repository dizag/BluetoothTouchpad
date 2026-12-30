package io.github.dizag.magnifier.core.voice

/** A line that ends in a number does not go on in the next: that is another amount. */
internal const val SAME_LINE = """[ \u00A0]*"""

/** The end of what is before a number. `$` would also take the end of the line before. */
internal const val HERE = """(?![\s\S])"""

/** The end of what is before a number, on the line of the number. */
internal const val UP_TO_HERE = "$SAME_LINE$HERE"

/** A line that begins with a capital letter is about something else: "Порции: 4", "Мин. време". */
internal const val NEW_ENTRY = """[\p{Lu}]"""

/** What is between a number and its unit. The photo may have a new line there. */
internal const val BEFORE_UNIT = """(?:$SAME_LINE|\s*(?!$NEW_ENTRY))"""

/** "1-1/2" is one and a half too. After a large number, as in "тип 500 ½ кг", the fraction is another amount. */
private val andFraction = """(?:$SAME_LINE(?:и$SAME_LINE)?|[-–])$fractionPattern"""
private const val SMALL_NUMBER = """\d{1,2}"""
internal val partPattern = """$SMALL_NUMBER$andFraction|$fractionPattern|(?:$NUMBER)(?:[.,]\d+)?"""

/** One number or two with a dash between them, in a pattern. They are its first two groups. */
internal val quantityPattern = """(?<![\w+])($partPattern)(?:$SAME_LINE[-–—]\s*($partPattern))?"""

private val mixed = pattern("($SMALL_NUMBER)$andFraction")
private val withDecimals = pattern("""($NUMBER)[.,](\d+)""")

private const val WIDEST_RANGE = 10

private fun nameless(gender: Gender) = UnitName("", "", gender)

/** One number of a quantity: "2", "1,5", "1/2" or "1 1/2". */
private class Part(private val text: String) {
    private val decimals = withDecimals.matchEntire(text)?.groupValues
    val fraction = fractionIn(text)

    /** What is before the point or the fraction, or null when there is only a fraction. */
    val whole: Long? =
        (decimals?.get(1) ?: if (fraction == null) text else mixed.matchEntire(text)?.groupValues?.get(1))
            ?.let(::numberIn)
    val isWhole = fraction == null && decimals == null
    val hasOneOrTwo = decimals == null && whole != null && whole % 10 in 1..2 && whole % 100 !in 11..12
    val hasName = listOfNotNull(whole, decimals?.get(2)?.let(::numberIn)).all { it < TOO_LARGE_NUMBER }

    /** Only for finding out which of two is more. */
    val value: Double
        get() = when {
            decimals == null -> (whole ?: 0).toDouble() + (fraction?.value ?: 0.0)
            partsThousands(decimals[1], text.filterNot { it.isDigit() }, decimals[2]) ->
                numberIn(decimals[1] + decimals[2]).toDouble()
            else -> "${numberIn(decimals[1])}.${digitsIn(decimals[2]).joinToString("")}".toDouble()
        }

    fun of(unit: UnitName): String = when {
        fraction == null -> amount(text, unit)
        whole == null -> "${fraction.beforeNoun} ${unit.one}"
        else -> "${cardinal(whole, unit.gender)} и ${fraction.alone} ${unit.many}"
    }

    fun withNoUnit(gender: Gender, isBeforeNoun: Boolean = true): String =
        if (whole == null && fraction != null && !isBeforeNoun) fraction.alone else of(nameless(gender)).trim()
}

/** How much of something: one number or a range, in which [to] is not empty. */
internal class Quantity(from: String, to: String) {
    private val first = if (to.isEmpty()) null else Part(from)
    private val last = Part(to.ifEmpty { from })
    private val parts = listOfNotNull(first, last)

    /** The whole part of the last number. */
    val number: Long = last.whole ?: 0

    /** Two numbers are the ends of a range only from less to more and not too far: "5 - 200 г" counts two things. */
    val isRange = first != null && first.value < last.value &&
        !(first.isWhole && last.isWhole && last.value > first.value * WIDEST_RANGE)
    val hasTwoNumbers = first != null

    /** The numbers with nothing of what is after the point. */
    val wholes: List<Long> = parts.map { it.value.toLong() }
    val isSimple = first == null && last.fraction == null
    val isOne = last.isWhole && number == 1L

    /** Whether a number in it is said in another way for each gender. */
    val hasOneOrTwo = parts.any { it.hasOneOrTwo }
    val hasFraction = parts.any { it.fraction != null }

    /** Whether the numbers are not too large to be said. */
    val hasName = parts.all { it.hasName }

    fun of(unit: UnitName): String = start(unit.gender) + last.of(unit)

    /** @param isBeforeNoun whether what is measured comes next */
    fun withNoUnit(isBeforeNoun: Boolean, gender: Gender = Gender.NEUTER): String =
        start(gender) + last.withNoUnit(gender, isBeforeNoun)

    private fun start(gender: Gender): String = when {
        first == null -> ""
        first.isWhole && last.isWhole -> "${first.withNoUnit(gender)}-"
        else -> "${first.withNoUnit(gender)} до "
    }
}

/** What the [quantityPattern] found. */
internal val Found.quantity: Quantity get() = Quantity(this[1], this[2])

private val insideNumber = pattern("""\d[.,/:\-–—]$HERE""")

/** Whether the number goes on before this place, as in a date, a time or a phone. */
internal val Found.isInsideNumber: Boolean get() = insideNumber.containsMatchIn(before)

/** The numbers up to 19 as they are said, without "one". */
internal val numbersInWords = (2L..19L).flatMap { number -> Gender.entries.map { cardinal(number, it) } }.toSet()

/** What is counted does not begin with these. */
internal val smallWords = setOf("от", "в", "във", "на", "и", "или", "с", "със", "за", "до", "при", "освен")
private val nounNext = pattern("""^\s+(?!(?:${anyOf(smallWords)})(?!\w))[а-яА-Я]""")

/** Whether what is measured may come next: a word that is not a small one, as in "1/2 от сместа". */
internal val Found.isBeforeNoun: Boolean get() = nounNext.containsMatchIn(after)
