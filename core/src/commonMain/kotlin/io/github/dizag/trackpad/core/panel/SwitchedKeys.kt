package io.github.dizag.trackpad.core.panel

/**
 * The keys of the arrows and the numbers together with the switches beside them. An arrow goes with
 * a switch that is on, also one turned on while the arrow is held: that is how text is selected.
 * Delete never does: with Shift, Windows and Linux would cut the selected text and lose what was
 * copied. So each of the two ends the other.
 */
class SwitchedKeys(
    private val keys: PanelKeys,
    private val mods: StickyMods,
) : PanelInput, PanelHold {
    /** Returns whether the press was taken. */
    fun press(k: PanelKey): Boolean {
        if (k == PanelKey.DELETE) letGo()
        return keys.press(k)
    }

    fun release(k: PanelKey) = keys.release(k)

    /** Returns whether the press was taken. */
    fun toggle(m: PanelMod): Boolean {
        keys.release(PanelKey.DELETE)
        return mods.toggle(m)
    }

    override fun clear() {
        keys.clear()
        mods.clear()
    }

    override fun letGo() {
        keys.letGo()
        mods.letGo()
    }
}
