package io.github.dizag.trackpad.core.typing

/** True between the two halves of one character, such as "🍯". */
internal fun String.isInsidePair(index: Int): Boolean =
    index in 1..<length && this[index].isLowSurrogate() && this[index - 1].isHighSurrogate()

/** The text one character at a time, the two halves of a pair together. */
internal fun String.wholeCharacters(): List<String> =
    (0..length).filterNot(::isInsidePair).zipWithNext(::substring)
