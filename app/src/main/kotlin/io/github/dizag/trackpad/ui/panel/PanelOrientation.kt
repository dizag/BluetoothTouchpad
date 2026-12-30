package io.github.dizag.trackpad.ui.panel

import android.content.pm.ActivityInfo
import io.github.dizag.trackpad.core.panel.PanelId

/** Upright the keys of a whole keyboard would be narrower than a finger. */
private val PanelId.needsLandscape get() = this == PanelId.LETTERS

/**
 * What to ask of the system while the panel is shown: to lay the screen sideways, also when rotation
 * is turned off, or nothing.
 */
fun PanelId.orientation(): Int = when {
    needsLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}

/** Whether the panel may be drawn on a screen that is [landscape] or not. */
fun PanelId.fits(landscape: Boolean): Boolean = landscape || !needsLandscape
