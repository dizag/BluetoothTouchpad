package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.profile.HostOs

enum class ClipboardCommand { COPY, PASTE }

/**
 * Copying and pasting with the computer's own keys, pressed and let go at once, so that a finger
 * that stays does not repeat them. [hold] is let go of first: with Shift the keys would mean
 * something else, and an arrow still down would go on moving the caret. [onCaretMoved] hears of
 * pasting, which changes the text there.
 */
class ClipboardKeys(
    private val held: HeldKeys,
    private val hold: PanelHold,
    private val os: () -> HostOs,
    private val onCaretMoved: () -> Unit,
) {
    /** Returns whether the press was taken. */
    fun press(c: ClipboardCommand): Boolean {
        hold.letGo()
        val stroke = strokeOf(c)
        // Refused when every key of the panels is.
        if (!held.key(stroke.usage, true, stroke.mods)) return false
        held.key(stroke.usage, false)
        if (c == ClipboardCommand.PASTE) onCaretMoved()
        return true
    }

    private fun strokeOf(c: ClipboardCommand): KeyStroke {
        val usage = when (c) {
            ClipboardCommand.COPY -> Keys.C
            ClipboardCommand.PASTE -> Keys.V
        }
        return KeyStroke(usage, if (os() == HostOs.MAC) Mods.GUI else Mods.CTRL)
    }
}
