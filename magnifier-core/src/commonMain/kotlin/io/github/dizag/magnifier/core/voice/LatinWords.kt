package io.github.dizag.magnifier.core.voice

private const val POSSESSIVE = "'s"
private val capitals = Regex("[A-Z]{2,5}")
private val insideName = Regex(
    "(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|(?<=[A-Za-z])(?=[0-9])|(?<=[0-9])(?=[A-Za-z])",
)
private val notPlainLatin = Regex("[\\u0300-\\u036F\\u00C0-\\u024F]")

/** The sounds of a Latin word that is in no dictionary. Each pair is replaced in the whole word before the next. */
private val letters = listOf(
    "sh" to "ш", "ch" to "ч", "zh" to "ж", "ts" to "ц", "ya" to "я", "yu" to "ю", "ph" to "ф", "th" to "т", "oo" to "у",
    "ee" to "и", "ck" to "к", "qu" to "кв", "a" to "а", "b" to "б", "c" to "к", "d" to "д", "e" to "е", "f" to "ф",
    "g" to "г", "h" to "х", "i" to "и", "j" to "дж", "k" to "к", "l" to "л", "m" to "м", "n" to "н", "o" to "о",
    "p" to "п", "q" to "к", "r" to "р", "s" to "с", "t" to "т", "u" to "у", "v" to "в", "w" to "у", "x" to "кс",
    "y" to "и", "z" to "з",
)

/** Writes Latin words with Bulgarian letters. */
internal class LatinWords(private val dictionary: Map<String, String>) {
    fun inBulgarian(word: String): String =
        known(word) ?: word.split(insideName).joinToString(" ") { known(it) ?: byLetters(it) }

    private fun known(word: String): String? {
        val small = word.lowercase()
        return dictionary[small]
            ?: small.takeIf { it.endsWith(POSSESSIVE) }?.let { dictionary[it.removeSuffix(POSSESSIVE)] }?.plus("с")
            ?: word.takeIf(capitals::matches)?.let(::spelled)
    }

    private fun byLetters(word: String): String {
        val plain = decomposed(word.lowercase()).replace(notPlainLatin, "")
        return letters.fold(plain) { said, (latin, bulgarian) -> said.replace(latin, bulgarian) }
    }
}
