package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys

/** [WORD] is the button labelled "Ctrl": the modifier that moves by words. */
enum class PanelMod { WORD, SHIFT }

/** A tap no longer than this leaves the modifier on: exactly 200 ms still latches. */
private const val LATCH_MS = 200L

/**
 * The modifier buttons: down while a finger holds them, or latched by a tap until the next one.
 * [onChange] hears which are lit.
 */
class StickyMods(
    private val held: HeldKeys,
    private val scheduler: Scheduler,
    private val wordMod: () -> Int,
    private val onChange: (Set<PanelMod>) -> Unit,
) : PanelInput {
    /** A modifier that is down on the computer. */
    private class Lit(val bit: Int, val sinceMs: Long) {
        var touched = true

        /** Whether lifting the finger now may latch it. */
        var mayLatch = true
    }

    private val lit = mutableMapOf<PanelMod, Lit>()

    /** Returns whether the press was taken. */
    fun press(m: PanelMod): Boolean {
        val on = lit[m]
        if (on == null) {
            val bit = if (m == PanelMod.SHIFT) Mods.SHIFT else wordMod()
            lit[m] = Lit(bit, scheduler.nowMs())
            val taken = held.mod(bit, true)
            changed()
            return taken
        }
        if (on.touched) return false
        // Latched: this touch only turns it off, when it ends.
        on.touched = true
        on.mayLatch = false
        return true
    }

    fun release(m: PanelMod) {
        val on = lit[m]?.takeIf { it.touched } ?: return
        on.touched = false
        if (on.mayLatch && scheduler.nowMs() - on.sinceMs <= LATCH_MS) return
        lit.remove(m)
        held.mod(on.bit, false)
        changed()
    }

    /** Another key was pressed: what is under a finger now is being held, not tapped. */
    fun keyUsed() = lit.values.forEach { it.mayLatch = false }

    /** The computer may want another word modifier now: a lit one that sends the old one is let go. */
    fun wordModChanged() {
        val on = lit[PanelMod.WORD]?.takeIf { it.bit != wordMod() } ?: return
        lit.remove(PanelMod.WORD)
        held.mod(on.bit, false)
        changed()
    }

    override fun clear() {
        if (lit.isEmpty()) return
        lit.values.forEach { held.mod(it.bit, false) }
        lit.clear()
        changed()
    }

    private fun changed() = onChange(lit.keys.toSet())
}
