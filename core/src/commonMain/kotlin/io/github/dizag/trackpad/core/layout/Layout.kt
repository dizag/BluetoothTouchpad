package io.github.dizag.trackpad.core.layout

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.typing.LayoutId

/**
 * The strokes of a text in its order; [skipped] are the characters the layout has no key for.
 * [typed] counts the characters that appear: some take more than one stroke.
 */
data class Encoded(
    val strokes: List<KeyStroke>,
    val skipped: String,
    val typed: Int = strokes.size,
)

/** How a computer set to [id] types: [map] holds the stroke of each character with Caps Lock off. */
class Layout(val id: LayoutId, private val map: Map<Char, KeyStroke>) : TextEncoder {
    override fun encode(text: String, capsLock: Boolean): Encoded {
        val strokes = mutableListOf<KeyStroke>()
        val skipped = StringBuilder()
        for (char in text) {
            val stroke = map[char]
            when {
                stroke == null -> skipped.append(char)
                capsLock && followsCapsLock(char) ->
                    strokes += stroke.copy(mods = stroke.mods xor Mods.SHIFT)
                else -> strokes += stroke
            }
        }
        return Encoded(strokes, skipped.toString())
    }

    // Caps Lock matters only where the two cases are different strokes. A digit or a mark has one
    // case; a pair mapped to the same stroke is a key on which Shift means something else.
    private fun followsCapsLock(char: Char): Boolean =
        map[char.lowercaseChar()] != map[char.uppercaseChar()]
}
