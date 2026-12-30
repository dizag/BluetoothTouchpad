package io.github.dizag.magnifier.core.text

internal fun Char.isCyrillic(): Boolean = this in '\u0400'..'\u04FF'

/** Whether at least half of the letters are Cyrillic, which is also so when there are none. */
internal fun String.isHalfCyrillic(): Boolean {
    val letters = filter { it.isLetter() }
    return letters.count { it.isCyrillic() } * 2 >= letters.length
}
