package io.github.dizag.magnifier.core.voice

private const val WORD = """[а-яА-Я]+(?:-[а-яА-Я]+)*"""
private val nextWords = pattern("""^(?:\s+$WORD){1,6}""")
private const val AND = "и"

/** "2 сварени, обелени картофа": both words are about the same noun. */
private val commaInside = pattern("""(?<=[а-я]и),(?=\s+[а-я]+и(?!\w))""")
private val otherEnd = pattern("""^\s+(?:(или|до)|и)\s+(?:$NUMBER|${anyOf(numbersInWords)})(?=\s)""")
private val between = pattern("""(?<!\w)между\s+$""", anyCase = true)

private val adverbs = setOf(
    "ситно", "едро", "дребно", "средно", "добре", "много", "леко", "тънко", "грубо", "фино", "прясно", "твърдо",
    "меко", "предварително",
)
private val adjective = pattern(
    """^(?:по-|най-)?(?:\w+(?:[^о]н|[аео]в|ск|[аеи]шк|ат|ят|ит)|гол[ея]м|мал[ъ]?к|ц[ея]л|зр[ея]л|кисел|лют|""" +
        """слад[ъ]?к|млад|дебел|тън[ъ]?к|дъл[ъ]?г|ед[ъ]?р|б[ея]л|ост[ъ]?р|топ[ъ]?л)[аяи]?$""",
)

/** The first word that is not an adjective, unless it is among the [known]. */
internal fun List<String>.noun(known: Set<String> = emptySet()): String? =
    firstOrNull { it in known || it != AND && !adjective.containsMatchIn(it) }

/** An ending that only words of one gender have, among those that come after a number. */
private class SureEnding(val gender: Gender, ending: String) {
    private val pattern = pattern("""\w(?:$ending)$""")

    fun isOf(word: String): Boolean = pattern.containsMatchIn(word)
}

/** How the words after a number show the gender: by a known noun, by the ending of a noun or by an adjective. */
private class NounForm(
    val known: Map<String, Gender>,
    val nounEndings: List<SureEnding>,
    val adjectiveEndings: List<SureEnding> = emptyList(),
)

private val afterOne = NounForm(
    genderOfOne,
    listOf(
        SureEnding(Gender.FEMININE, "ица|ция|[бвджйклмнпрчтшщ]ка"),
        SureEnding(Gender.MASCULINE, "ник|он|ър|ор"),
    ),
    listOf(
        SureEnding(Gender.FEMININE, "ена|оляма"),
        SureEnding(Gender.MASCULINE, "[^с]ен|ан|олям"),
    ),
)

/** The adjectives after 2 and more are the same for each gender. */
private val afterMany = NounForm(
    genderOfMany,
    listOf(
        SureEnding(Gender.FEMININE, "[^н]ици|ции|[бвйлмнпрчш]ки"),
        SureEnding(Gender.MASCULINE, "ника|она"),
    ),
)

/** Where an amount is likely to stand, and not the number of something: "Канал 1 излъчва". */
private val amountPlace = pattern(
    """(?:^|[\n(,:;•–—-]\s*|(?:^|[\s(])(?:с|със|от|по|за|на|до|и|или|около)\s+|(?:ете|йте)\s+)$""",
    anyCase = true,
)

/** The gender of what is counted, or null when it is not sure. */
internal fun genderOfCounted(found: Found): Gender? {
    val quantity = found.quantity
    if (!quantity.hasOneOrTwo || isAfterPlace(found)) return null
    val other = otherEnd.find(found.after)
        ?.takeIf { it.groupValues[1].isNotEmpty() || between.containsMatchIn(found.before) }
    val words = wordsIn(found.after.drop(other?.value.orEmpty().length))
    val isLikely = amountPlace.containsMatchIn(found.before)
    val asOne = genderOf(words, afterOne, isLikely)
    val asMany = genderOf(words, afterMany, isLikely)
    return when {
        other == null && quantity.isOne -> asOne
        quantity.hasFraction -> asMany ?: asOne
        else -> asMany
    }
}

/** The words up to the first that is small or a name. */
internal fun wordsIn(text: String): List<String> = nextWords.find(text.replace(commaInside, ""))?.value.orEmpty()
    .singleSpaced().split(" ")
    .takeWhile { it == it.lowercase() || it.length > 1 && it == it.uppercase() }
    .map { it.lowercase() }
    .withoutSmallWords()
    .filterNot { it in adverbs }

/** "And" may be between two adjectives, as in "2 сварени и обелени картофа". */
private fun List<String>.withoutSmallWords(): List<String> =
    if (firstOrNull() in smallWords) emptyList() else takeWhile { it == AND || it !in smallWords }

/** @param isLikely whether the endings may decide when the noun is not known */
private fun genderOf(words: List<String>, form: NounForm, isLikely: Boolean): Gender? {
    val noun = words.noun(form.known.keys)
    form.known[noun]?.let { return it }
    if (!isLikely) return null
    val sure = form.nounEndings.firstOrNull { noun != null && it.isOf(noun) }
        ?: form.adjectiveEndings.firstOrNull { words.isNotEmpty() && it.isOf(words.first()) }
    return sure?.gender
}
