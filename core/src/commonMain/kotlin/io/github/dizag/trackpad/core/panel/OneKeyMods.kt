package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * Modifiers that last for one key: a tap turns one on until the next key or the next tap. Under a
 * finger it stays on for any number of keys. Each is a bit of [Mods]; [onChange] hears which are on.
 */
class OneKeyMods(
    private val held: HeldKeys,
    private val onChange: (Int) -> Unit,
) : PanelInput {
    private class On {
        var touched = true

        /** Lifting the finger turns it off. */
        var endsWithTouch = false
    }

    private val on = mutableMapOf<Int, On>()

    /** Those that are on. */
    val lit: Int get() = bits(on.keys)

    /** Those on without a finger: the next key takes them with it. */
    val waiting: Int get() = bits(untouched())

    /** Returns whether the press was taken. */
    fun press(mod: Int): Boolean {
        val already = on[mod]
        if (already == null) {
            // Refused while a text is typed; then it must not look on either.
            if (!held.mod(mod, true)) return false
            on[mod] = On()
            onChange(lit)
            return true
        }
        if (already.touched) return false
        already.touched = true
        already.endsWithTouch = true
        return true
    }

    fun release(mod: Int) {
        val released = on[mod]?.takeIf { it.touched } ?: return
        released.touched = false
        if (released.endsWithTouch) turnOff(setOf(mod))
    }

    /** A key was pressed, with everything that is on. */
    fun keyUsed() {
        on.values.filter { it.touched }.forEach { it.endsWithTouch = true }
        turnOff(untouched())
    }

    override fun clear() = turnOff(on.keys.toSet())

    private fun untouched(): Set<Int> = on.filterValues { !it.touched }.keys

    private fun turnOff(mods: Set<Int>) {
        if (mods.isEmpty()) return
        mods.forEach {
            on.remove(it)
            held.mod(it, false)
        }
        onChange(lit)
    }

    private fun bits(mods: Set<Int>): Int = mods.fold(0, Int::or)
}
