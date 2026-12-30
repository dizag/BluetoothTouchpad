package io.github.dizag.magnifier.core.voice

internal val months = listOf(
    "януари", "февруари", "март", "април", "май", "юни",
    "юли", "август", "септември", "октомври", "ноември", "декември",
)

private const val YEAR = """(1\d{3}|20\d{2})"""
private const val YEAR_MARK = """(?:г\.|год\.)"""
private const val BETWEEN_YEARS = """(\s*(?:-|–|—|и|или|до)\s*)"""

private fun yearOrdinal(digits: String) = ordinal(numberIn(digits), OrdinalForm.FEMININE)

private fun dayOf(day: String, month: String) = "${ordinal(numberIn(day), OrdinalForm.MASCULINE)} $month"

private fun Found.date(month: Int?): String =
    months.getOrNull((month ?: 0) - 1)?.let { "${dayOf(this[1], it)} ${yearOrdinal(this[3])} година" } ?: whole

/** Dates, years and decades. */
internal val dates = listOf(
    PatternRule("""\b(\d{1,2})\.(\d{1,2})\.(\d{4})(?:\s?$YEAR_MARK)?""") { it.date(numberIn(it[2]).toInt()) },
    PatternRule("""\b(\d{1,2})\.([IVXХ]{1,4})\.(\d{4})(?:\s?$YEAR_MARK)?""") { it.date(romanNumber(it[2])) },
    PatternRule("""\b(\d{1,2})\s+(${months.joinToString("|")})(?:\s+(\d{4})(?:\s?(?:г\.|година))?)?""") {
        dayOf(it[1], it[2]) + if (it[3].isEmpty()) "" else " ${yearOrdinal(it[3])} година"
    },
    PatternRule("""\b$YEAR$BETWEEN_YEARS$YEAR\s?$YEAR_MARK""", anyCase = true) {
        "${yearOrdinal(it[1])}${it[2]}${yearOrdinal(it[3])} година"
    },
    PatternRule("""\b(годин(?:и|ите)\s+)$YEAR$BETWEEN_YEARS$YEAR\b""", anyCase = true) {
        it[1] + yearOrdinal(it[2]) + it[3] + yearOrdinal(it[4])
    },
    PatternRule("""\b(\d{3,4})\s?г\.""") { "${yearOrdinal(it[1])} година" },
    PatternRule("""\b(\d{3,4})(\s+година)""") { yearOrdinal(it[1]) + it[2] },
    PatternRule("""\b(годин(?:а|ата|и|ите)\s+)(\d{3,4})\b""", anyCase = true) { it[1] + yearOrdinal(it[2]) },
    PatternRule(
        """\b((?:през|в|във|от|до|след|преди|около|към|между)\s+)$YEAR(?=\s*(?:[.,;:!?)\]»“”—–]|$))""",
        anyCase = true,
    ) { it[1] + yearOrdinal(it[2]) },
    PatternRule(
        """\b(през\s+)$YEAR\b(?!-)""" +
            """(?!\s*(?:%|души|човека|души|километра|метра|лв|лева|евро|долара|години|часа|дни|пъти))""",
        anyCase = true,
    ) { it[1] + yearOrdinal(it[2]) },
    PatternRule("""\b(\d{2,4})-те\b""") { "${fullForm(numberIn(it[1]))}те" },
)
