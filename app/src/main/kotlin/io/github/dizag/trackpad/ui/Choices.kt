package io.github.dizag.trackpad.ui

import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup
import io.github.dizag.trackpad.R

/** One radio button for each of [values]; one is always chosen. */
internal class Choices<T>(
    private val group: RadioGroup,
    values: List<T>,
    initial: T,
    private val label: (T) -> String,
) {
    private val buttons = values.associateBy {
        RadioButton(group.context).apply {
            id = View.generateViewId()
            minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
            group.addView(this)
        }
    }

    init {
        relabel()
        group.check(buttons.entries.first { it.value == initial }.key.id)
    }

    val chosen: T get() = buttons.entries.first { it.key.id == group.checkedRadioButtonId }.value

    /** For a look of their own. */
    fun forEachButton(action: (RadioButton) -> Unit) = buttons.keys.forEach(action)

    fun relabel() = buttons.forEach { (button, value) -> button.text = label(value) }

    fun onChange(action: () -> Unit) = group.setOnCheckedChangeListener { _, _ -> action() }
}
