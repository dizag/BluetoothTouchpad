package io.github.dizag.magnifier.core.voice

private const val ENGLISH = "[en]"
private val englishPart = Regex("""\[en\][\s\S]*?\[/en\]""")

/** Writes a text as it is said: numbers, units, abbreviations, acronyms and signs become words. */
class BulgarianNormalizer(data: VoiceData) {
    /** Each rule counts on what those before it have already read. */
    private val rules: List<TextRule> =
        listOf(foreignLetters, compoundWords(data.words), phoneNumbers) + signs + dates + clockTimes +
            numeralEndings + amounts + plainNumbers + abbreviations + scaledCurrency + romanNumerals +
            latinCapitals(data.acronyms) + cyrillicAcronyms(data.acronyms, data.words) + spokenNumerals

    /** @throws IllegalArgumentException when there is a number of a trillion or more, as in the original */
    fun normalize(text: String): String {
        val whole = composed(text)
        var from = 0
        val said = buildString {
            for (part in englishPart.findAll(whole)) {
                append(read(whole.substring(from, part.range.first))).append(part.value)
                from = part.range.last + 1
            }
            append(read(whole.substring(from)))
        }
        return withMarksApart(said)
    }

    /** What is marked as English stays as it is, even when the mark is not closed. */
    private fun read(text: String): String =
        if (text.startsWith(ENGLISH)) text else rules.fold(text) { read, rule -> rule.apply(read) }
}
