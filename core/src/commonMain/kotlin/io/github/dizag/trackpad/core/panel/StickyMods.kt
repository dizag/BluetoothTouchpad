package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys

/** [WORD] is the modifier that moves by words: which one it is depends on the computer. */
enum class PanelMod { WORD, SHIFT }

/**
 * The modifier buttons: a press turns one on, and it stays down on the computer until the next.
 * [onChange] hears which are on.
 */
class StickyMods(
    private val held: HeldKeys,
    private val wordMod: () -> Int,
    private val onChange: (Set<PanelMod>) -> Unit,
) : PanelInput, PanelHold {
    /** The modifiers that are on, each with the bit that is down on the computer. */
    private val on = mutableMapOf<PanelMod, Int>()

    /** Returns whether the press was taken. */
    fun toggle(m: PanelMod): Boolean {
        if (m in on) {
            turnOff(m)
            return true
        }
        val bit = if (m == PanelMod.SHIFT) Mods.SHIFT else wordMod()
        // Refused while a text is typed or with no computer; then it is not on for the user either.
        if (!held.mod(bit, true)) return false
        on[m] = bit
        changed()
        return true
    }

    /** The computer may want another word modifier now: one that is on and sends the old one is let go. */
    fun wordModChanged() {
        val bit = on[PanelMod.WORD] ?: return
        if (bit != wordMod()) turnOff(PanelMod.WORD)
    }

    override fun clear() {
        if (on.isEmpty()) return
        on.clear()
        changed()
    }

    override fun letGo() {
        on.values.forEach { held.mod(it, false) }
        clear()
    }

    private fun turnOff(m: PanelMod) {
        on.remove(m)?.let { held.mod(it, false) }
        changed()
    }

    private fun changed() = onChange(on.keys.toSet())
}
