package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.ports.Observed

/** What the screen with the panels needs from the application. */
interface PanelsHost {
    val panelInUse: PanelInUse

    val panelLeaving: PanelLeaving

    val panelActions: PanelActions

    val lettersActions: LettersActions

    /** The modifiers of the arrows that are on. */
    val litModifiers: Observed<Set<PanelMod>>

    /** The modifiers of the letters that are on, as bits of [Mods]. */
    val litLettersModifiers: Observed<Int>

    val computerLabels: ComputerLabels
}
