package io.github.dizag.magnifier.core.voice

/** A line that ends in a number does not go on in the next: that is another amount. */
internal const val SAME_LINE = """[ \u00A0]*"""
private val andFraction = """$SAME_LINE(?:и$SAME_LINE)?$fractionPattern"""
private val partPattern = """(?:$NUMBER)$andFraction|$fractionPattern|(?:$NUMBER)(?:[.,]\d+)?"""

/** One number or two with a dash between them, in a pattern. They are its first two groups. */
internal val quantityPattern = """(?<![\w+])($partPattern)(?:$SAME_LINE[-–—]\s*($partPattern))?"""

private val mixed = pattern("($NUMBER)$andFraction")
private val withDecimals = pattern("""($NUMBER)[.,](\d+)""")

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

    /** In "тип 500 – 200 г" the dash is not between the ends of a range: the first number counts something else. */
    private fun start(gender: Gender): String = when {
        first == null -> ""
        !first.isWhole || !last.isWhole -> "${first.withNoUnit(gender)} до "
        (first.whole ?: 0) < number -> "${first.withNoUnit(gender)}-"
        else -> "${first.withNoUnit(Gender.NEUTER)} – "
    }
}

/** What the [quantityPattern] found. */
internal val Found.quantity: Quantity get() = Quantity(this[1], this[2])

private val insideNumber = pattern("""\d[.,/:\-–—]$""")

/** Whether the number goes on before this place, as in a date, a time or a phone. */
internal val Found.isInsideNumber: Boolean get() = insideNumber.containsMatchIn(before)

/** The numbers up to 19 as they are said, without "one". */
internal val numbersInWords = (2L..19L).flatMap { number -> Gender.entries.map { cardinal(number, it) } }.toSet()

/** What is counted does not begin with these. */
internal val smallWords = setOf("от", "в", "във", "на", "и", "или", "с", "със", "за", "до", "при", "освен")
private val nounNext = pattern("""^\s+(?!(?:${anyOf(smallWords)})(?!\w))[а-яА-Я]""")

/** Whether what is measured may come next: a word that is not a small one, as in "1/2 от сместа". */
internal val Found.isBeforeNoun: Boolean get() = nounNext.containsMatchIn(after)
