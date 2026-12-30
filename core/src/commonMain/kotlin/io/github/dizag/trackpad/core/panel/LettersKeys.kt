package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * The keys of the letters panel, named by their usage. A key that stays touched repeats.
 * Each takes the [mods] that are on with it. [onText] says what a press does to the text there.
 */
class LettersKeys(
    held: HeldKeys,
    scheduler: Scheduler,
    private val mods: OneKeyMods,
    private val onText: (TextChange) -> Unit,
) : PanelInput, PanelHold {
    private val touched = TouchedKeys<Int>(held, scheduler)

    /** Returns whether the press was taken. */
    fun press(usage: Int): Boolean {
        // Asked first: a key that is refused must not send a modifier to the computer.
        if (!touched.takes(usage)) return false
        val stroke = KeyStroke(usage, mods.forKey())
        if (!touched.press(usage, stroke)) return false
        onText(stroke.textChange())
        return true
    }

    fun release(usage: Int) = touched.release(usage)

    /**
     * The finger on [mod] is lifted. A key that went with it stops repeating: without the modifier
     * it would mean something else, and with it nobody holds it any more.
     */
    fun releaseMod(mod: Int) {
        if (mods.release(mod)) letGo()
    }

    /** As [releaseMod], for a touch that was taken away. */
    fun cancelMod(mod: Int) {
        if (mods.cancel(mod)) letGo()
    }

    override fun clear() = touched.clear()

    override fun letGo() = touched.letGo()
}
