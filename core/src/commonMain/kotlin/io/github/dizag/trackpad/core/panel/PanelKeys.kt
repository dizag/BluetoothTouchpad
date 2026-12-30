package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.layout.Layout
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.Language

enum class PanelKey {
    UP, DOWN, LEFT, RIGHT,
    N0, N1, N2, N3, N4, N5, N6, N7, N8, N9,
    COMMA, POINT, PLUS, MINUS, TIMES, DIVIDE,
    ENTER, BACKSPACE, DELETE,
}

/**
 * The keys of the arrows and numbers panels. A key that stays touched repeats.
 * [onText] says what a press does to the text there.
 */
class PanelKeys(
    held: HeldKeys,
    scheduler: Scheduler,
    private val profile: () -> ComputerProfile,
    private val onText: (TextChange) -> Unit,
    private val layouts: (LayoutId) -> Layout = Layouts::get,
) : PanelInput, PanelHold {
    private val touched = TouchedKeys<PanelKey>(held, scheduler)

    /** Returns whether the press was taken. */
    fun press(k: PanelKey): Boolean {
        val stroke = strokeOf(k)
        // Refused while a text is typed or with no computer; then the text there is not touched either.
        if (!touched.press(k, stroke)) return false
        onText(stroke.textChange())
        return true
    }

    fun release(k: PanelKey) = touched.release(k)

    override fun clear() = touched.clear()

    override fun letGo() = touched.letGo()

    private fun strokeOf(k: PanelKey): KeyStroke = when (k) {
        // The decimal marks depend on the language; the rest of the keys do not.
        PanelKey.COMMA -> markStroke(',', Keys.COMMA)
        PanelKey.POINT -> markStroke('.', Keys.PERIOD)
        else -> KeyStroke(usageOf(k))
    }

    private fun markStroke(mark: Char, otherwise: Int): KeyStroke {
        val now = profile()
        val ofLayout = if (now.current == Language.BULGARIAN) {
            layouts(now.layout).encode(mark.toString(), capsLock = false).strokes.singleOrNull()
        } else {
            null
        }
        return ofLayout ?: KeyStroke(otherwise)
    }

    private fun usageOf(k: PanelKey): Int = when (k) {
        PanelKey.UP -> Keys.UP_ARROW
        PanelKey.DOWN -> Keys.DOWN_ARROW
        PanelKey.LEFT -> Keys.LEFT_ARROW
        PanelKey.RIGHT -> Keys.RIGHT_ARROW
        // The top row, not the keypad: without Num Lock the keypad digits are arrows.
        PanelKey.N0 -> Keys.D0
        PanelKey.N1 -> Keys.D1
        PanelKey.N2 -> Keys.D2
        PanelKey.N3 -> Keys.D3
        PanelKey.N4 -> Keys.D4
        PanelKey.N5 -> Keys.D5
        PanelKey.N6 -> Keys.D6
        PanelKey.N7 -> Keys.D7
        PanelKey.N8 -> Keys.D8
        PanelKey.N9 -> Keys.D9
        // The keypad operators are the same in every language and without Num Lock.
        PanelKey.PLUS -> Keys.KEYPAD_PLUS
        PanelKey.MINUS -> Keys.KEYPAD_MINUS
        PanelKey.TIMES -> Keys.KEYPAD_MULTIPLY
        PanelKey.DIVIDE -> Keys.KEYPAD_DIVIDE
        PanelKey.ENTER -> Keys.ENTER
        PanelKey.BACKSPACE -> Keys.BACKSPACE
        PanelKey.DELETE -> Keys.DELETE
        PanelKey.COMMA, PanelKey.POINT -> error("$k has no fixed usage")
    }
}
