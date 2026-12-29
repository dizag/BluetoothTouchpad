package io.github.dizag.trackpad.ui

import android.graphics.Rect
import android.view.View

private const val EDGE_DP = 40

/** Swipes that start at the side edges of this view are its own, not the system's "back". */
fun View.keepSideSwipes() {
    val edge = (EDGE_DP * resources.displayMetrics.density).toInt()
    systemGestureExclusionRects = listOf(Rect(0, 0, edge, height), Rect(width - edge, 0, width, height))
}
