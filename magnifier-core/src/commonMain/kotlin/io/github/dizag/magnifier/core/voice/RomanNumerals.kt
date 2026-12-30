package io.github.dizag.magnifier.core.voice

private const val CYRILLIC_TEN = 'Х'
private const val UP_TO_39 = "X{0,3}(?:IX|IV|V?I{0,3})"

private val upTo39 = Regex(UP_TO_39)
private val digits = mapOf('I' to 1, 'V' to 5, 'X' to 10)

/** The value of a numeral up to XXXIX, in which the ten may be the Cyrillic letter, or null for anything else. */
internal fun romanNumber(text: String): Int? {
    val latin = text.replace(CYRILLIC_TEN, 'X')
    if (!upTo39.matches(latin)) return null
    val values = latin.map(digits::getValue)
    return values.withIndex().sumOf { (at, value) -> if (value < (values.getOrNull(at + 1) ?: 0)) -value else value }
}

private val feminine = setOf(
    "глава", "част", "книга", "серия", "песен", "сцена", "картина", "точка", "година", "световна", "олимпиада",
)
private val neuter = setOf("действие", "издание", "поле", "ниво", "място")
private val numbered = setOf("глава", "част", "том", "книга", "клас", "действие", "песен", "раздел")

private val nameBefore = pattern("""(?:^|[\s„“"«(])[А-Я][а-я]+\s$""")
private val centuryAfter = pattern("""^\s+(?:век|в\.)""")

/** Roman numerals are ordinals. One letter is a numeral only where the words around it say so. */
internal val romanNumerals = listOf(
    PatternRule("""(?<![\w+])[ХXIV]*Х[ХXIV]*(?![\w+])""") { found ->
        found.whole.takeIf { it.length < 2 || romanNumber(it) == null } ?: found.whole.replace(CYRILLIC_TEN, 'X')
    },
    PatternRule(
        """((?:[А-Яа-я]+\s+)?)(?<![\w+])(?=[IVX])($UP_TO_39)(?![\w+])(\s+[А-Яа-я]+)?""",
    ) { found ->
        val (before, numeral, after) = Triple(found[1], found[2], found[3])
        val around = listOf(before, after).map { word -> word.filterNot { it.isSpace() }.lowercase() }
        val isNumeral = numeral.length > 1 || around.any { it in numbered } ||
            nameBefore.containsMatchIn(found.before + before) || centuryAfter.containsMatchIn(after + found.after)
        when {
            !isNumeral -> found.whole
            else -> before + ordinal(romanNumber(numeral)?.toLong() ?: 0, formBetween(around)) + after
        }
    },
)

private fun formBetween(around: List<String>): OrdinalForm {
    val next = around.last()
    return when {
        around.any { it in feminine } -> OrdinalForm.FEMININE
        around.any { it in neuter } -> OrdinalForm.NEUTER
        next.length >= 3 && next.last() in "ая" && !next.startsWith("век") -> OrdinalForm.FEMININE
        else -> OrdinalForm.MASCULINE
    }
}
