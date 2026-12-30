package io.github.dizag.trackpad.ui.panel

/** Hears that the panel shown, whichever it is, is no longer shown, or that another takes its place. */
fun interface PanelLeaving {
    fun left()
}
