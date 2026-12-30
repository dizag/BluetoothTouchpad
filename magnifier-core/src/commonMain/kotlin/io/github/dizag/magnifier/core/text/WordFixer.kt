package io.github.dizag.magnifier.core.text

/**
 * Undoes the typical mistakes of recognition in a Bulgarian word. It is careful on purpose: a word with a capital,
 * a digit or a Latin letter may be a dose or the name of a medicine and is never changed.
 */
class WordFixer(private val words: WordList) {
    fun fix(word: String): String {
        if (word.any { it.isUpperCase() || it.isDigit() || (it.isLetter() && !it.isCyrillic()) }) return word
        return fromList(withHardVowels(word))
    }

    /** Bulgarian spells "ь" only between a consonant and "о", and has no "ы": both are a misread "ъ". */
    private fun withHardVowels(word: String): String =
        CharArray(word.length) { index ->
            val letter = word[index]
            val softSign = letter == 'ь' &&
                word.getOrNull(index - 1)?.let { it in CONSONANTS } == true &&
                word.getOrNull(index + 1) == 'о'
            if (letter == 'ы' || (letter == 'ь' && !softSign)) 'ъ' else letter
        }.concatToString()

    private fun fromList(word: String): String {
        // "па" is a listed word, but on a package it is nearly always a misread "на".
        if (word != "па" && word in words) return word
        val candidates = word.indices
            .flatMap { index ->
                CONFUSIONS[word[index]].orEmpty().map { word.substring(0, index) + it + word.substring(index + 1) }
            }
            .filter { it in words }
            .distinct()
        return candidates.singleOrNull() ?: word
    }

    private companion object {
        const val CONSONANTS = "бвгджзйклмнпрстфхцчшщ"

        /** The letter that was read, and what it may have been on the paper. */
        val CONFUSIONS = mapOf(
            'п' to "н",
            'ш' to "н",
            'ц' to "н",
            'т' to "г",
            'и' to "н",
            'н' to "пи",
            'о' to "с",
            'е' to "с",
        )
    }
}
