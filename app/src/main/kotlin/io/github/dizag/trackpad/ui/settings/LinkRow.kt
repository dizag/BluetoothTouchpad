package io.github.dizag.trackpad.ui.settings

import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import io.github.dizag.trackpad.R

/** A row that leads elsewhere. */
fun ViewGroup.addLinkRow(name: Int, onClick: () -> Unit) {
    val row = Button(context, null, android.R.attr.buttonBarButtonStyle)
    row.setText(name)
    row.isAllCaps = false
    row.gravity = Gravity.START or Gravity.CENTER_VERTICAL
    row.textSize = 16f
    row.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
    row.setOnClickListener { onClick() }
    addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
