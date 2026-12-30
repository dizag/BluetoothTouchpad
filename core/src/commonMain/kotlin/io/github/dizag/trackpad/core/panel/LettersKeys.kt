package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * The keys of the letters panel, named by their usage and down on the computer for as long as they
 * are touched. Each takes the [mods] that are on with it. [onText] says what a press does to the text there.
 */
class LettersKeys(
    held: HeldKeys,
    private val mods: OneKeyMods,
    private val onText: (TextChange) -> Unit,
) : PanelInput, PanelHold {
    private val down = StrokesDown<Int>(held)

    /** Returns whether the press was taken. */
    fun press(usage: Int): Boolean {
        // They stay down as long as the key, so that the computer repeats the key with them.
        val stroke = KeyStroke(usage, mods.lit)
        if (!down.press(usage, stroke)) return false
        mods.keyUsed()
        onText(stroke.textChange())
        return true
    }

    fun release(usage: Int) = down.release(usage)

    override fun clear() = down.clear()

    override fun letGo() = down.letGo()
}
