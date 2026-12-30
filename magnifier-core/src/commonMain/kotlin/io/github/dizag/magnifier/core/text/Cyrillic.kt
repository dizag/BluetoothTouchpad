package io.github.dizag.magnifier.core.text

internal fun Char.isCyrillic(): Boolean = this in '\u0400'..'\u04FF'
