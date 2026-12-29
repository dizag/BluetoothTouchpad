package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * The buttons of one computer held from several places: a button goes down with its first holder
 * and up with its last. Letting go of everything goes through here to [output], so that nothing
 * stays counted as held.
 */
class SharedButtons(
    private val out: PointerOut,
    private val output: Releasable,
) : Releasable {
    private val holds = mutableListOf<MutableSet<MouseButton>>()

    /** The way to [out] of one holder of the buttons; movement and scrolling pass through. */
    fun holder(): PointerOut = Holder(mutableSetOf<MouseButton>().also(holds::add))

    override fun releaseAll() {
        forget()
        output.releaseAll()
    }

    override fun letGo() {
        forget()
        output.letGo()
    }

    override fun linkLost() {
        forget()
        output.linkLost()
    }

    private fun forget() = holds.forEach { it.clear() }

    private fun isHeld(b: MouseButton) = holds.any { b in it }

    private inner class Holder(private val mine: MutableSet<MouseButton>) : PointerOut by out {
        override fun button(b: MouseButton, down: Boolean) {
            if (down) {
                val first = !isHeld(b)
                mine.add(b)
                if (first) out.button(b, true)
            } else if (mine.remove(b) && !isHeld(b)) {
                out.button(b, false)
            }
        }
    }
}
