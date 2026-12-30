package io.github.dizag.magnifier.core.voice

private const val AMOUNT = """((?:$NUMBER)(?:[.,]\d+)?)"""
internal const val AFTER_UNIT = """(?=[\s.,;:!?)/]|$)"""

private val money = Regex("(.+)[.,]([0-9]{2})")
private val numberWithPoint = pattern("""(\d+)([.,])(\d+)""")
private val oneOfThem = pattern("""(?:^|\s)[НнЗз]а\s+$""")

private val readAlone = unitNames.filterValues { it.alone != null }.keys

/** Numbers with a unit or a currency, and units with no number. */
internal val amounts = listOf(
    PatternRule("""(?<![\w.,])$AMOUNT\s?(${anyOf(unitNames.keys)})$AFTER_UNIT""") {
        amount(it[1], unitNames.getValue(it[2])) + it.dotAfter(it[2])
    },
    PatternRule("""(?<![\w.,])(€|\$)\s?$AMOUNT""") { amount(it[2], unitNames.getValue(it[1])) },
    PatternRule("""(?:(/)\s?|(?<![\w.,]))(${anyOf(readAlone)})$AFTER_UNIT""") {
        val unit = unitNames.getValue(it[2])
        val name = when {
            it[1].isNotEmpty() -> " на ${unit.one}"
            oneOfThem.containsMatchIn(it.before) -> unit.one
            else -> unit.alone
        }
        name + it.dotAfter(it[2])
    },
)

/** "5 милиона лв.", after the scale is written in full. */
internal val scaledCurrency = PatternRule("""\b(милиона|милиарда|хиляди|милион|милиард|хиляда)\s?(лв\.|лв\b|€|\$)""") {
    "${it[1]} ${unitNames.getValue(it[2]).many}${it.dotAfter(it[2])}"
}

internal fun Found.dotAfter(unit: String) = if (unit.endsWith(".")) sentenceDot else ""

internal fun amount(number: String, unit: UnitName): String {
    inCents(number, unit)?.let { return it }
    val (whole, mark, fraction) = numberWithPoint.matchEntire(number)?.destructured
        ?: return if (number.none { it in POINTS }) unit.of(numberIn(number)) else withPoint(number, unit)
    return when {
        partsThousands(whole, mark, fraction) -> unit.of(numberIn(whole + fraction))
        fraction.all { it == '0' } -> unit.of(numberIn(whole))
        else -> withPoint(number, unit)
    }
}

private fun inCents(number: String, unit: UnitName): String? {
    val cents = unit.cents ?: return null
    val (whole, hundredths) = money.matchEntire(number)?.destructured ?: return null
    if (hundredths == "00") return null
    val small = cents.of(numberIn(hundredths))
    val large = numberIn(whole)
    return if (large == 0L) small else "${unit.of(large)} и $small"
}

private fun withPoint(number: String, unit: UnitName): String {
    val point = number.indexOfAny(POINTS)
    return "${withPoint(number.take(point), number.drop(point + 1))} ${unit.many}"
}

private val POINTS = charArrayOf('.', ',')
