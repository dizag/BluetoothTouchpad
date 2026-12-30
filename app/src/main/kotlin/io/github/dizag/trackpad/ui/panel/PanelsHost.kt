package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.command.KeyCap
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ui.AppHidden

/** What the screen with the panels needs from the application. */
interface PanelsHost {
    val panelActions: PanelActions

    val lettersActions: LettersActions

    /** The modifiers of the arrows that are on. */
    val litModifiers: Observed<Set<PanelMod>>

    /** The modifiers of the letters that are on, as bits of [Mods]. */
    val litLettersModifiers: Observed<Int>

    /** The modifier the word button sends to the computer in force. */
    val wordModifier: Observed<KeyCap>

    /** The system of the computer in force. */
    val hostOs: Observed<HostOs>

    val appHidden: AppHidden
}
