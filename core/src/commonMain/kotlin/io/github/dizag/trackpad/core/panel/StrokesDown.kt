package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.HeldKeys

/** The keys of a panel under a finger and what each of them sent, so that lifting it lets go of just that. */
internal class StrokesDown<K>(private val held: HeldKeys) : PanelInput, PanelHold {
    private val down = mutableMapOf<K, KeyStroke>()

    /** Returns whether the press was taken. */
    fun press(k: K, stroke: KeyStroke): Boolean {
        if (k in down) return false
        // Modifiers that only an earlier key has would get into this one: fingers overlap in fast typing.
        down.filterValues { it.mods and stroke.mods.inv() != 0 }.keys.forEach(::release)
        if (!held.key(stroke.usage, true, stroke.mods)) return false
        down[k] = stroke
        return true
    }

    fun release(k: K) {
        val stroke = down.remove(k) ?: return
        held.key(stroke.usage, false)
    }

    override fun clear() = down.clear()

    override fun letGo() = down.keys.toList().forEach(::release)
}
