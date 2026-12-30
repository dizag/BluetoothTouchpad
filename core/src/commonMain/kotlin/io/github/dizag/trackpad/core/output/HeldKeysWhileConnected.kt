package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.KeyStroke

/** Keys that are pressed only while there is a computer to press them on; letting go always passes. */
class HeldKeysWhileConnected(
    private val held: HeldKeys,
    private val connected: () -> Boolean,
) : HeldKeys {
    override fun takesPresses(): Boolean = connected() && held.takesPresses()

    override fun tap(stroke: KeyStroke): Boolean = connected() && held.tap(stroke)

    override fun mod(mod: Int, down: Boolean): Boolean = (!down || connected()) && held.mod(mod, down)
}
