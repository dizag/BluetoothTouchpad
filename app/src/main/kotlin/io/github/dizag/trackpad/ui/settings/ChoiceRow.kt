package io.github.dizag.trackpad.ui.settings

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import io.github.dizag.trackpad.R

/** One of the two answers of a choice. */
class Option(val name: Int, val note: Int? = null)

/** A choice of one of two, under its name. [onChange] hears whether it is the second. */
fun ViewGroup.addChoiceRow(
    name: Int,
    first: Option,
    second: Option,
    secondChosen: Boolean,
    onChange: (second: Boolean) -> Unit,
) {
    val heading = TextView(context)
    heading.setText(name)
    heading.setTextColor(Color.WHITE)
    heading.textSize = 16f
    heading.isAccessibilityHeading = true
    heading.setPadding(0, resources.getDimensionPixelSize(R.dimen.row_gap), 0, 0)
    addView(heading, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    val group = RadioGroup(context)
    val buttons = listOf(first, second).map { option ->
        RadioButton(context).also {
            it.id = View.generateViewId()
            it.text = context.rowText(option.name, option.note)
            // A screen reader hears which choice this answer belongs to.
            it.contentDescription = listOfNotNull(name, option.name, option.note)
                .joinToString { part -> context.getString(part) }
            it.setTextColor(Color.WHITE)
            it.textSize = 16f
            it.minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            it.isSaveEnabled = false
            group.addView(it, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }
    group.check(buttons[if (secondChosen) 1 else 0].id)
    group.setOnCheckedChangeListener { _, checked -> onChange(checked == buttons[1].id) }
    addView(group, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
