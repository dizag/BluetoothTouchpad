package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.hid.Mods

/** What the letters panel does, as the screen says it: its keys are usages, its modifiers bits of [Mods]. */
interface LettersActions : KeyActions<Int> {
    fun modDown(mod: Int)

    fun modUp(mod: Int)

    /** The touch was taken away, not lifted. */
    fun modCancelled(mod: Int)
}
