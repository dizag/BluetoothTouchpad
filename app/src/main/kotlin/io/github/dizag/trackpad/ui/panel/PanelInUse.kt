package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ui.ScreenValue

/**
 * Which panel is in use, whatever screen shows it: one that replaces another, as after a turn of
 * the phone, goes on with the same. After the application was hidden it is the trackpad.
 */
class PanelInUse(private val panel: ScreenValue<PanelId>) : Observed<PanelId> by panel {
    fun use(p: PanelId) = panel.set(p)

    /** No screen of the application is seen any more. */
    fun appHidden() = use(PanelId.TRACKPAD)
}
