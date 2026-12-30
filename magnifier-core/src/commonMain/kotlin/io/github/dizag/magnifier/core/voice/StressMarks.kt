package io.github.dizag.magnifier.core.voice

internal const val ACUTE = '\u0301'
internal const val GRAVE = '\u0300'

/** The vowels of Bulgarian. "ѝ" and "ѐ" are not here: they are taken as a letter with a mark. */
internal const val VOWELS = "аеиоуъюя"

internal fun Char.isVowel(): Boolean = lowercaseChar() in VOWELS

internal fun Char.isStressMark(): Boolean = this == ACUTE || this == GRAVE

/** The letters that carry the mark of stress in themselves. */
private val stressedLetters = "ѝЍѐЀ".associateWith { decomposed(it.toString()) }

internal fun withMarksApart(text: String): String =
    text.map { stressedLetters[it] ?: it.toString() }.joinToString("")

/** @property stress which vowel is stressed, or null where nothing says it */
internal class MarkedWord(val letters: String, val stress: Int?)

/** Takes the mark out of a word: "+" before the vowel or an accent after it. Marks that make no sense are left out. */
internal fun markedWord(text: String): MarkedWord {
    val marked = buildList {
        var vowels = 0
        text.forEachIndexed { at, character ->
            when {
                character == '+' -> add(vowels.takeIf { text.getOrNull(at + 1)?.isVowel() == true })
                character.isStressMark() -> add((vowels - 1).takeIf { at > 0 && text[at - 1].isVowel() })
                character.isVowel() -> vowels++
            }
        }
    }
    return MarkedWord(withoutMarks(text), marked.singleOrNull())
}

internal fun withoutMarks(text: String): String = text.filterNot { it == '+' || it.isStressMark() }

/** Puts a mark on the vowel with this number. */
internal fun stressed(word: String, vowel: Int): String {
    val at = word.indices.filter { word[it].isVowel() }[vowel]
    return word.substring(0, at + 1) + GRAVE + word.substring(at + 1)
}
