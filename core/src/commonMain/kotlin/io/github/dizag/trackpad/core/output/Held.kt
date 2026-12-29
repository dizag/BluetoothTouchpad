package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.KeyStroke

/** The keys and modifiers the user wants down. */
internal class Held {
    private var mods = 0

    /** Each with the modifiers that go up with it. */
    private val keys = mutableListOf<KeyStroke>()

    /** Returns true if the state changed. A seventh key does not fit and is ignored. */
    fun key(usage: Int, down: Boolean, withMods: Int): Boolean = when {
        !down -> keys.removeAll { it.usage == usage }
        keys.any { it.usage == usage } || keys.size == HidReport.Keyboard.MAX_KEYS -> false
        else -> keys.add(KeyStroke(usage, withMods))
    }

    /** Returns true if the state changed. */
    fun mod(mod: Int, down: Boolean): Boolean {
        val before = mods
        mods = if (down) mods or mod else mods and mod.inv()
        return mods != before
    }

    fun report() = HidReport.Keyboard(
        keys.fold(mods) { all, key -> all or key.mods },
        keys.map { it.usage },
    )

    fun clear() {
        mods = 0
        keys.clear()
    }
}
