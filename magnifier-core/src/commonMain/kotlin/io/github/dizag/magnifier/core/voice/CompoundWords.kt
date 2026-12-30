package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.WordList

private val firstParts = (
    "много малко няколко добре после радио видео аудио фото кино авто био еко евро аеро гео термо теле турбо техно " +
        "вице хидро електро микро макро нано мото моно стерео метео агро ретро псевдо крипто"
    ).split(" ").toSet()

private const val SHORTEST_FIRST = 3
private const val SHORTEST_SECOND = 4

/** A long word that is not known is cut in two known ones, so that each gets its own stress. */
internal fun compoundWords(words: WordList): TextRule =
    PatternRule("""(?<![\u0400-\u04FF\u0300\u0301+])[а-я]{7,}(?![\u0400-\u04FF\u0300\u0301+])""") { found ->
        val word = found.whole
        val cut = if (word in words) null else (word.length - SHORTEST_SECOND downTo SHORTEST_FIRST).firstOrNull {
            isCompound(word.take(it), word.drop(it), words)
        }
        if (cut == null) word else "${word.take(cut)} ${word.drop(cut)}"
    }

private fun isCompound(first: String, second: String, words: WordList) =
    first.last() in "ое" && hasTwoVowels(first) && hasTwoVowels(second) &&
        !(second.length == SHORTEST_SECOND && first.length < 5) && second != "тата" &&
        (first in firstParts || isFromAdjective(first, words)) && second in words

/** "тъмно" of "тъмен": the feminine form is a word as well. */
private fun isFromAdjective(first: String, words: WordList): Boolean {
    if (!first.endsWith("о") || first.length < 4 || first !in words) return false
    val feminine = if (first[first.length - 2] == 'ь') first.dropLast(2) + "я" else first.dropLast(1) + "а"
    return feminine in words
}

private fun hasTwoVowels(word: String) = word.count { it.isVowel() } >= 2
