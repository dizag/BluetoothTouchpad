package io.github.dizag.magnifier.core.text

/** Picks the voice for a text: by its letters for Bulgarian, by accents and short words between the other two. */
object LanguageGuess {
    fun of(text: String): ReadingLanguage {
        val letters = text.filter { it.isLetter() }
        if (letters.isNotEmpty() && letters.count { it.isCyrillic() } * 2 >= letters.length) {
            return ReadingLanguage.BULGARIAN
        }
        val small = text.lowercase()
        val words = small.split(NOT_LETTERS)
        val french = small.count { it in FRENCH_ACCENTS } + words.count { it in FRENCH_WORDS }
        val english = words.count { it in ENGLISH_WORDS }
        return if (french > english) ReadingLanguage.FRENCH else ReadingLanguage.ENGLISH
    }

    private val NOT_LETTERS = Regex("""[^a-zà-ÿœ]+""")
    private const val FRENCH_ACCENTS = "àâçéèêëîïôùûœ"
    private val FRENCH_WORDS = setOf(
        "le", "la", "les", "un", "une", "des", "du", "de", "et", "est", "au", "aux", "pour", "avec", "sans", "dans",
        "sur", "par", "ou", "ne", "pas", "après", "avant", "jour", "fois",
    )
    private val ENGLISH_WORDS = setOf(
        "the", "an", "and", "is", "are", "of", "to", "in", "for", "with", "without", "before", "after", "take", "not",
        "or", "you", "your", "this", "day",
    )
}
