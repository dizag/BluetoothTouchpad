package io.github.dizag.trackpad.core.output

/** Keys that are pressed only while there is a computer to press them on; letting go always passes. */
class HeldKeysWhileConnected(
    private val held: HeldKeys,
    private val connected: () -> Boolean,
) : HeldKeys {
    override fun takesPresses(): Boolean = connected() && held.takesPresses()

    override fun key(usage: Int, down: Boolean, withMods: Int): Boolean =
        passes(down) && held.key(usage, down, withMods)

    override fun mod(mod: Int, down: Boolean): Boolean = passes(down) && held.mod(mod, down)

    private fun passes(down: Boolean) = !down || connected()
}
