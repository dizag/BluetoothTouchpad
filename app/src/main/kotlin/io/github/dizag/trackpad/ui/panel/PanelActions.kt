package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod

/** What the arrows and numbers panels do, as the screen says it. */
interface PanelActions {
    fun keyDown(k: PanelKey)

    fun keyUp(k: PanelKey)

    /** Turns [m] on, or off if it is on. */
    fun toggle(m: PanelMod)

    fun clipboard(c: ClipboardCommand)

    /** The panel is no longer shown, or another takes its place. */
    fun left()
}
