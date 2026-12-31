package io.github.dizag.trackpad.core.text

/**
 * Writes the numbers of an English text in digits: the speech model gives them in words. Below ten
 * a number stays a word, as in "one of them", unless nothing but numbers was said.
 */
internal object EnglishNumbers {
    fun inDigits(text: String): String {
        val words = EnglishWords(text)
        val numbers = numbersIn(words)
        val numbersOnly = numbers.sumOf { it.words } == words.size
        val written = StringBuilder()
        var copied = 0
        for (number in numbers.filter { numbersOnly || !it.small }) {
            written.append(text, copied, words.startOf(number.at)).append(number.digits)
            copied = words.endOf(number.at + number.words - 1)
        }
        return written.append(text, copied, text.length).toString()
    }

    private fun numbersIn(words: EnglishWords): List<EnglishNumber> = buildList {
        var at = 0
        while (at < words.size) {
            val number = EnglishNumberReader(words, at).read()
            if (number != null && !words.isPartOfAWord(number)) add(number)
            at += number?.words ?: 1
        }
    }

    /** "ten-year", "ten's" and "twenty first" are no numbers to write in digits. */
    private fun EnglishWords.isPartOfAWord(number: EnglishNumber): Boolean {
        val next = number.at + number.words
        return isTiedAfter(next - 1) || followingIn(ORDINALS, next) ||
            (this[next] == "and" && followingIn(ORDINALS, next + 1))
    }

    private fun EnglishWords.followingIn(set: Set<String>, index: Int): Boolean = this[index] in set

    private val ORDINALS = setOf(
        "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth",
        "eleventh", "twelfth", "thirteenth", "fourteenth", "fifteenth", "sixteenth", "seventeenth",
        "eighteenth", "nineteenth", "hundredth", "thousandth",
    )
}
