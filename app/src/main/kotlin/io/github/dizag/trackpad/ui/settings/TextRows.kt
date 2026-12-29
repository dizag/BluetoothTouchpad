package io.github.dizag.trackpad.ui.settings

import android.graphics.Color
import android.view.ViewGroup
import android.widget.TextView
import io.github.dizag.trackpad.R

/** The name over a group of rows. */
fun ViewGroup.addHeading(name: Int) {
    val heading = TextView(context)
    heading.setText(name)
    heading.setTextColor(Color.WHITE)
    heading.textSize = 16f
    heading.isAccessibilityHeading = true
    heading.setPadding(0, resources.getDimensionPixelSize(R.dimen.row_gap), 0, 0)
    addView(heading, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}

/** Something to read, not to touch. A screen reader hears it when it changes. */
fun ViewGroup.addTextRow(text: CharSequence) {
    val row = TextView(context)
    row.text = text
    row.setTextColor(context.getColor(R.color.note_text))
    row.textSize = 14f
    row.accessibilityLiveRegion = TextView.ACCESSIBILITY_LIVE_REGION_POLITE
    val gap = resources.getDimensionPixelSize(R.dimen.row_gap)
    row.setPadding(0, gap, 0, gap)
    addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
