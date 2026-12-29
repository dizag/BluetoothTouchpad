package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.HidReport

/** The keys and modifiers the user wants down. */
internal class Held {
    private var mods = 0
    private val usages = mutableListOf<Int>()

    /** Returns true if the state changed. A seventh key does not fit and is ignored. */
    fun key(usage: Int, down: Boolean): Boolean = when {
        !down -> usages.remove(usage)
        usage in usages || usages.size == HidReport.Keyboard.MAX_KEYS -> false
        else -> usages.add(usage)
    }

    /** Returns true if the state changed. */
    fun mod(mod: Int, down: Boolean): Boolean {
        val before = mods
        mods = if (down) mods or mod else mods and mod.inv()
        return mods != before
    }

    fun report() = HidReport.Keyboard(mods, usages.toList())

    fun clear() {
        mods = 0
        usages.clear()
    }
}
