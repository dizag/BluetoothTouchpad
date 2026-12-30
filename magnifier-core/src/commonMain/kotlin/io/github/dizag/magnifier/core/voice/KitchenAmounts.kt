package io.github.dizag.magnifier.core.voice

/** Says the amounts of recipes in words, before the text goes to the rules for any text, which misread them. */
object KitchenAmounts {
    private val rules: List<TextRule> = listOf(decimalPoints) + kitchenUnits.map(::numbered) + knownUnits +
        numbersOfPeople + numbersEndingAsPeople + oneAndTwo + fractionsWithNoUnit +
        kitchenUnits.filter { it.isReadAlone }.map(::alone)

    /** What is not an amount comes back as it was. */
    fun inWords(text: String): String = rules.fold(text) { read, rule -> rule.apply(read) }
}

private const val POINT_IN_NUMBER = """(?<![\d.,])([1-9]\d{0,2})\.(\d{3})(?![\d.,])"""

/** The unit after the last number is that of all of them: "от 1.200 до 1.500 кг". */
private val anotherNumber = """(?:$SAME_LINE[-–—]\s*|\s+(?:до|или|и)\s+)(?:$partPattern)"""

/** Nobody cooks with "1.250 кг" of thousands. The other rules take the point for one between the thousands. */
private val decimalPoints = PatternRule(
    POINT_IN_NUMBER + """(?=(?:$anotherNumber)*$BEFORE_UNIT(?:кг|kg|л|l|килограма?|литра|литър)$END_OF_NAME)""",
    anyCase = true,
) { found -> "${found[1]},${found[2]}" }

/** A unit that may begin a line does not belong to the number at the end of the line before. */
private fun numbered(unit: KitchenUnit) = QuantityRule(
    """${if (unit.mayBeginLine) SAME_LINE else BEFORE_UNIT}(${unit.afterNumber})""",
) { found, quantity ->
    if (unit.isOther(found)) null else quantity.of(unit.name) + found.endOf(found[3])
}

/** Those which are also years and hours are among the [kitchenUnits]. */
private val otherUnits = unitNames - setOf("г.", "ч.")

/** The other rules know these units, but not their ranges and fractions. */
private val knownUnits = QuantityRule("""$BEFORE_UNIT(${anyOf(otherUnits.keys)})$AFTER_UNIT""") { found, quantity ->
    if (quantity.isSimple) null else quantity.of(otherUnits.getValue(found[3])) + found.endOf(found[3])
}

/** The other rules say every number with no unit in the neuter. */
private val oneAndTwo = QuantityRule("""(?=\s+[а-яА-Я])""") { found, quantity ->
    genderOfCounted(found)?.takeIf { it != Gender.NEUTER }?.let { quantity.withNoUnit(isBeforeNoun = true, it) }
}

private val fractionsWithNoUnit = QuantityRule("""(?!\w|-\w)""") { found, quantity ->
    if (!quantity.hasFraction || isNotFraction(found)) null else quantity.withNoUnit(found.isBeforeNoun)
}

private val manyBefore =
    pattern("""(?<!\w)(?:${anyOf(numbersInWords + "няколко" + "половина")})$UP_TO_HERE""", anyCase = true)
private val numberBefore = pattern("""[\p{N}]$UP_TO_HERE""")

private fun alone(unit: KitchenUnit) = PatternRule("""(?<![\w.])${unit.alone}""") { found ->
    if (numberBefore.containsMatchIn(found.before)) return@PatternRule found.whole
    val name = if (manyBefore.containsMatchIn(found.before)) unit.name.many else unit.name.one
    val said = if (found.whole.first().isUpperCase()) name.replaceFirstChar { it.uppercaseChar() } else name
    said + found.endOf(found.whole)
}

/** The dot of the sentence, and a space where the photo had none after the dot of the unit. */
private fun Found.endOf(unit: String): String =
    dotAfter(unit) + if (unit.endsWith(".") && after.firstOrNull()?.isLetterOrDigit() == true) " " else ""
