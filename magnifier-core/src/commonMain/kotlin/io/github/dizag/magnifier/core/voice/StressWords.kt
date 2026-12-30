package io.github.dizag.magnifier.core.voice

private val word = Regex("[а-яА-ЯѝЍѐЀ$GRAVE$ACUTE]+")

/**
 * A word in which there is a choice of a vowel to stress.
 *
 * @property letters in small letters, with no marks
 * @property at where the word is in the text with no marks
 * @property marked the vowel that a mark in the text stresses, if any
 */
internal class StressWord(val letters: String, val at: IntRange, val isCapital: Boolean, val marked: Int?) {
    /** At which letter each vowel is. */
    val vowels: List<Int> = letters.indices.filter { letters[it].isVowel() }
}

/** Finds the words with two vowels or more in a text, whose marks are taken out for the places of the words. */
internal fun stressWords(text: String): List<StressWord> {
    var marksBefore = 0
    return word.findAll(text).mapNotNull { found ->
        val letters = found.value.filterNot { it.isStressMark() }
        val start = found.range.first - marksBefore
        marksBefore += found.value.length - letters.length
        if (vowelsIn(letters) < 2) return@mapNotNull null
        StressWord(
            letters = letters.lowercase(),
            at = start until start + letters.length,
            isCapital = letters.first().isUpperCase(),
            marked = lastMarked(found.value),
        )
    }.toList()
}

/** Takes the marks out of the letters that have them in themselves, in the words with a choice only. */
internal fun withChoicesApart(text: String): String = word.replace(text) { found ->
    withMarksApart(found.value).takeIf { vowelsIn(it) >= 2 } ?: found.value
}

private fun vowelsIn(text: String) = text.count { it.isVowel() }

private fun lastMarked(word: String): Int? {
    val before = word.take(word.indexOfLast { it.isStressMark() }.coerceAtLeast(0))
    return (vowelsIn(before) - 1).takeIf { it >= 0 }
}
