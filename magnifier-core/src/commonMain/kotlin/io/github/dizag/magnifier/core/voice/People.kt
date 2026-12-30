package io.github.dizag.magnifier.core.voice

private val ofPeople = mapOf(2L to "двама", 3L to "трима", 4L to "четирима", 5L to "петима", 6L to "шестима")
private val lastOfPeople = ofPeople.keys.max()
private val people = setOf("души", "човека", "човек", "хора")
private const val GUESTS = "гости"
private const val ADULTS = "възрастни"
private val children = setOf("деца", "дете")

private val forWhom = pattern("""(?<!\w)(?:за|между)\s+(?:от\s+)?$""", anyCase = true)
private val withChildren =
    pattern("""^\s+$ADULTS\s+(?:и|или|с|със)\s+(?:(?:$NUMBER)\s+)?(?:${anyOf(children)})(?!\w)""")
private val orOthers = pattern("""^\s+$ADULTS\s+или\s+(?!\d|(?:${anyOf(children)})(?!\w))""")
private val visits = pattern("""^\s+$GUESTS\s+(?:на|в|във|у)(?!\w)""")

/** People are counted with numbers of their own up to six: "двама души". */
internal val numbersOfPeople = PatternRule(
    """(?<![\w+])($NUMBER)(?:$SAME_LINE(?:[-–—]\s*|(до|или|и)\s+)($NUMBER))?(?=\s+[а-яА-Я])""",
) { found ->
    val numbers = listOf(found[1], found[3]).filter { it.isNotEmpty() }.map(::numberIn)
    if (found.isInsideNumber || numbers.any { it >= TOO_LARGE_NUMBER } || !isOfPeople(found)) {
        found.whole
    } else {
        spoken(numbers, found[2], isRange = numbers.first() < numbers.last() && !isNumberOfPlace(found))
    }
}

/** "4-ма" is how many people there are. "7-ма" is not: it is the seventh. */
internal val numbersEndingAsPeople = PatternRule("""(?<![\w+])([2-6])-ма(?!\w)""") { found ->
    if (found.isInsideNumber) found.whole else ofPeople.getValue(numberIn(found[1]))
}

/** @param between the word between the two numbers, or empty when it is a dash */
private fun spoken(numbers: List<Long>, between: String, isRange: Boolean): String =
    when {
        numbers.size == 1 || between.isNotEmpty() || isRange ->
            sameKind(numbers).joinToString(" ${between.ifEmpty { "до" }} ")
        else -> "${cardinal(numbers.first())} – ${sameKind(numbers.takeLast(1)).single()}"
    }

/** The two kinds of numbers do not go together: "шест до осем души" and not "шестима до осем". */
private fun sameKind(numbers: List<Long>): List<String> {
    val isUpToSix = numbers.all { it <= lastOfPeople }
    return numbers.map { ofPeople[it]?.takeIf { isUpToSix } ?: cardinal(it, Gender.MASCULINE) }
}

private fun isOfPeople(found: Found): Boolean {
    val words = wordsIn(found.after)
    return when (words.noun()) {
        in people -> true
        GUESTS -> forWhom.containsMatchIn(found.before) ||
            !isAfterPlace(found) && !visits.containsMatchIn(found.after)
        null, in children -> words.firstOrNull() == ADULTS && areAdults(found)
        else -> false
    }
}

/** Adults with no noun after them may still be hens: "Кокошки: 2 възрастни". */
private fun areAdults(found: Found): Boolean = withChildren.containsMatchIn(found.after) ||
    forWhom.containsMatchIn(found.before) && !orOthers.containsMatchIn(found.after)
