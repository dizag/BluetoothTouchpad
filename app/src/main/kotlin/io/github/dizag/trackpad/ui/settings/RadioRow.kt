package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import android.widget.RadioGroup
import io.github.dizag.trackpad.ui.Choices

/** A choice of one of [values], under its name. [onPick] hears the one the user takes. */
fun <T> ViewGroup.addRadioRow(
    name: Int,
    values: List<T>,
    chosen: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
) {
    addHeading(name)
    val group = RadioGroup(context)
    val choices = Choices(group, values, chosen, label)
    choices.forEachButton {
        it.styleAsRow()
        // A screen reader hears which choice this answer belongs to.
        it.contentDescription = "${context.getString(name)}, ${it.text}"
        it.isSaveEnabled = false
    }
    // Set after the first check, which is not the user's.
    choices.onChange { onPick(choices.chosen) }
    addView(group, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
