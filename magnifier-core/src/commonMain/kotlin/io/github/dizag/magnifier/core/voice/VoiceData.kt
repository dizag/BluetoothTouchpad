package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.WordList

/**
 * The dictionaries of the voice.
 *
 * @property acronyms how an acronym in capitals is said, of both alphabets
 * @property numberStress which vowel is stressed in the words of numbers, which the stress model does not know well
 * @property latinWords how a Latin word is said in Bulgarian letters
 * @property stressPieces the vocabulary of the stress model: the place of a piece is its number
 * @property symbols the sounds of the voice model: the place of a sound is its number
 */
class VoiceData(
    val acronyms: Map<String, String>,
    val numberStress: Map<String, Int>,
    val latinWords: Map<String, String>,
    val stressPieces: List<String>,
    val symbols: List<String>,
) {
    /** The whole words of the vocabulary, which also tell whether something is a word at all. */
    internal val words: WordList by lazy {
        val known = stressPieces.filterNot { it.isEmpty() || it.startsWith(PIECE_INSIDE_WORD) }.map(::composed).toSet()
        WordList { it in known }
    }
}

/** What a piece of the vocabulary that does not begin a word starts with. */
internal const val PIECE_INSIDE_WORD = "##"
