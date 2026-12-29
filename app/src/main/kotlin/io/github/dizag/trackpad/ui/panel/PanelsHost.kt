package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.ui.AppHidden
import io.github.dizag.trackpad.ui.ScreenValue

/** What the screen with the panels needs from the application. */
interface PanelsHost {
    val panelActions: PanelActions

    /** The modifiers that are down or latched. */
    val litModifiers: ScreenValue<Set<PanelMod>>

    /** The modifier the word button sends to the computer in force. */
    val wordModifier: ScreenValue<Int>

    val appHidden: AppHidden
}
