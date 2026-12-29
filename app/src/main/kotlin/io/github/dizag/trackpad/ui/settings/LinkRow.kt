package io.github.dizag.trackpad.ui.settings

import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button

/** A row that leads elsewhere. */
fun ViewGroup.addLinkRow(name: Int, onClick: () -> Unit) = addLinkRow(context.getString(name), onClick)

fun ViewGroup.addLinkRow(name: CharSequence, onClick: () -> Unit) {
    val row = Button(context, null, android.R.attr.buttonBarButtonStyle)
    row.text = name
    row.isAllCaps = false
    row.gravity = Gravity.START or Gravity.CENTER_VERTICAL
    row.sizeAsRow()
    row.setOnClickListener { onClick() }
    addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
