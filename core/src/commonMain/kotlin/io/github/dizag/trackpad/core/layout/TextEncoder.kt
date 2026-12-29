package io.github.dizag.trackpad.core.layout

/** Says which strokes put a text on a computer. */
interface TextEncoder {
    fun encode(text: String, capsLock: Boolean): Encoded
}
