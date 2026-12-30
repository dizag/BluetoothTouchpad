package io.github.dizag.trackpad.ui.panel

import android.content.res.Configuration
import android.view.View
import io.github.dizag.trackpad.core.panel.PanelId

/** The views of the panels on one screen, one of them visible. */
class PanelViews(
    private val place: PanelHost,
    private val trackpad: View,
    val arrows: KeyGridView,
    val numbers: KeyGridView,
    val letters: KeyGridView,
    /** Stands in for a panel that waits for the phone to be turned. */
    private val turnNote: View,
) {
    /** Whether the phone is on its side. */
    val landscape = place.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    fun show(panel: PanelId) = place.show(if (panel.fits(landscape)) viewOf(panel) else turnNote)

    private fun viewOf(panel: PanelId): View = when (panel) {
        PanelId.TRACKPAD -> trackpad
        PanelId.ARROWS -> arrows
        PanelId.NUMBERS -> numbers
        PanelId.LETTERS -> letters
    }
}
