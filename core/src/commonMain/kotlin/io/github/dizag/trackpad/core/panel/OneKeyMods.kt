package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * Modifiers that last for one key: a tap turns one on until the next key or the next tap. Under a
 * finger it stays on for any number of keys. Each is a bit of [Mods]; [onChange] hears which are on.
 *
 * Nothing goes to the computer until a key does: Alt or Win by itself opens a menu there, and here
 * it may be a tap that was thought better of. The key takes with it what is [lit]; what is under a
 * finger then stays down until the finger is lifted, so that Cmd held through Tab, Tab goes on switching.
 */
class OneKeyMods(
    private val held: HeldKeys,
    private val onChange: (Int) -> Unit,
) : PanelInput, PanelHold {
    private class On {
        var touched = true

        /** Lifting the finger turns it off. */
        var endsWithTouch = false

        /** It is down on the computer, where a key went with it. */
        var isDown = false
    }

    private val on = mutableMapOf<Int, On>()

    /** Those that are on: the next key takes them with it. */
    val lit: Int get() = on.keys.fold(0, Int::or)

    /** Returns whether the press was taken. */
    fun press(mod: Int): Boolean {
        val already = on[mod]
        if (already == null) {
            // Where a key would be refused, it must not look on either.
            if (!held.takesPresses()) return false
            on[mod] = On()
            onChange(lit)
            return true
        }
        if (already.touched) return false
        already.touched = true
        already.endsWithTouch = true
        return true
    }

    /** Returns whether a key went with it while it was under the finger. */
    fun release(mod: Int): Boolean {
        val released = on[mod]?.takeIf { it.touched } ?: return false
        released.touched = false
        if (released.endsWithTouch) turnOff(listOf(mod))
        return released.isDown
    }

    /**
     * The touch was taken away, not lifted: that is no tap, and nothing may stay on after it.
     * Returns the same as [release].
     */
    fun cancel(mod: Int): Boolean {
        val cancelled = on[mod]?.takeIf { it.touched } ?: return false
        turnOff(listOf(mod))
        return cancelled.isDown
    }

    /**
     * What the key about to be pressed takes with it. Those under a finger go down here, before the
     * key: they must be down on their own to stay so after it.
     */
    fun forKey(): Int {
        val taken = lit
        val (touched, waiting) = on.keys.partition { on.getValue(it).touched }
        touched.forEach {
            val taking = on.getValue(it)
            taking.endsWithTouch = true
            taking.isDown = true
            held.mod(it, true)
        }
        turnOff(waiting)
        return taken
    }

    override fun clear() {
        if (on.isEmpty()) return
        on.clear()
        onChange(lit)
    }

    override fun letGo() = turnOff(on.keys.toList())

    private fun turnOff(mods: List<Int>) {
        if (mods.isEmpty()) return
        mods.forEach {
            on.remove(it)
            held.mod(it, false)
        }
        onChange(lit)
    }
}
