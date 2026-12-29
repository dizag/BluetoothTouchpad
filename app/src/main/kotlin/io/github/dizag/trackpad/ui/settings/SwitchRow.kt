package io.github.dizag.trackpad.ui.settings

import android.graphics.Color
import android.view.ViewGroup
import android.widget.Switch
import io.github.dizag.trackpad.R

/** A choice that is on or off. One view, so the whole row is tapped and read out together. */
fun ViewGroup.addSwitchRow(name: Int, checked: Boolean, note: Int? = null, onChange: (Boolean) -> Unit) {
    val row = Switch(context)
    row.text = context.rowText(name, note)
    row.setTextColor(Color.WHITE)
    row.textSize = 16f
    row.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
    val gap = resources.getDimensionPixelSize(R.dimen.row_gap)
    row.setPadding(0, gap, 0, gap)
    // What is shown comes from the store, not from a saved state of the view.
    row.isSaveEnabled = false
    row.isChecked = checked
    row.setOnCheckedChangeListener { _, on -> onChange(on) }
    addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
