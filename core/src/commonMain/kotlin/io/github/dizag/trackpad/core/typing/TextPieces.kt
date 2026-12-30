package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.Language

/** A part of a text that is typed with the computer in one [language]. */
internal data class TextPiece(val text: String, val language: Language)

private val CYRILLIC = '\u0400'..'\u052F'

private val COMBINING_MARKS = setOf(
    CharCategory.NON_SPACING_MARK,
    CharCategory.COMBINING_SPACING_MARK,
    CharCategory.ENCLOSING_MARK,
)

/**
 * The text as pieces of one alphabet and at most [longest] characters, so that each is typed in its
 * language and a stop between two of them is soon obeyed. Together they are the text.
 */
internal fun piecesOf(text: String, longest: Int = 100): List<TextPiece> =
    alphabetRunsOf(text).flatMap { run -> run.text.cutInto(longest).map { run.copy(text = it) } }

/** What is no letter stays with the letters before it, or else with the first ones. */
private fun alphabetRunsOf(text: String): List<TextPiece> {
    if (text.isEmpty()) return emptyList()
    val runs = mutableListOf<TextPiece>()
    var language = text.firstOrNull { it.isLetter() }?.let(::languageOf) ?: Language.OTHER
    var start = 0
    text.forEachIndexed { index, char ->
        if (char.isLetter() && languageOf(char) != language) {
            runs += TextPiece(text.substring(start, index), language)
            language = languageOf(char)
            start = index
        }
    }
    runs += TextPiece(text.substring(start), language)
    return runs
}

private fun languageOf(letter: Char): Language =
    if (letter in CYRILLIC) Language.BULGARIAN else Language.OTHER

private fun String.cutInto(longest: Int): List<String> = buildList {
    var rest = this@cutInto
    while (rest.length > longest) {
        val cut = rest.cutNear(longest)
        add(rest.substring(0, cut))
        rest = rest.substring(cut)
    }
    if (rest.isNotEmpty()) add(rest)
}

/**
 * Where the first piece ends: after the last space or line break that fits, else as far as fits.
 * Only a character longer than [longest] makes a piece longer than that.
 */
private fun String.cutNear(longest: Int): Int {
    val fitting = (longest downTo 1).filter(::canCutAt)
    return fitting.firstOrNull { this[it - 1] == ' ' || this[it - 1] == '\n' }
        ?: fitting.firstOrNull()
        ?: (longest + 1..length).first(::canCutAt)
}

/** False inside a surrogate pair and between a letter and its combining mark. */
private fun String.canCutAt(index: Int): Boolean =
    index == length ||
        this[index].category !in COMBINING_MARKS &&
        !(this[index].isLowSurrogate() && this[index - 1].isHighSurrogate())
