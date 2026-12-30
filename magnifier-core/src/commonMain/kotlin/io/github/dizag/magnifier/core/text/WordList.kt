package io.github.dizag.magnifier.core.text

/** The known words of a language, written in small letters. */
fun interface WordList {
    operator fun contains(word: String): Boolean
}
