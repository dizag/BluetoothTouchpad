package io.github.dizag.trackpad.ui.settings

import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.command.combination
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs

/**
 * Puts a combination together: the four modifiers and one key, or the modifiers alone.
 * An empty one cannot be saved. [onCancel] hears that the user gave up.
 */
fun strokeDialog(
    context: Context,
    title: Int,
    initial: KeyStroke?,
    os: HostOs,
    onSave: (KeyStroke) -> Unit,
    onCancel: () -> Unit = {},
): AlertDialog {
    val builder = AlertDialog.Builder(context)
    val themed = builder.context
    val target = themed.resources.getDimensionPixelSize(R.dimen.touch_target)

    val content = LinearLayout(themed)
    content.orientation = LinearLayout.VERTICAL
    content.setPadding(target / 2, 0, target / 2, 0)
    val boxes = listOf(Mods.CTRL, Mods.ALT, Mods.SHIFT, Mods.GUI).associateWith { mod ->
        CheckBox(themed).also {
            it.text = StrokeNames.modifier(mod, os)
            it.minHeight = target
            it.isChecked = initial != null && initial.mods and mod != 0
            content.addView(it)
        }
    }
    // The first place is for no key.
    val usages = listOf(0) + StrokeNames.keys
    val names = listOf(themed.getString(R.string.no_key)) + StrokeNames.keys.map(StrokeNames::key)
    val keys = Spinner(themed)
    keys.adapter = ArrayAdapter(themed, android.R.layout.simple_spinner_dropdown_item, names)
    keys.minimumHeight = target
    keys.contentDescription = themed.getString(R.string.key_choice)
    keys.setSelection(usages.indexOf(initial?.usage ?: 0).coerceAtLeast(0))
    content.addView(keys)

    fun chosen() = combination(
        boxes.entries.filter { it.value.isChecked }.fold(0) { mods, box -> mods or box.key },
        usages[keys.selectedItemPosition.coerceAtLeast(0)],
    )

    val dialog = builder
        .setTitle(title)
        .setView(ScrollView(themed).also { it.addView(content) })
        .setPositiveButton(R.string.save) { _, _ -> chosen()?.let(onSave) }
        .setNegativeButton(R.string.cancel) { dialog, _ -> dialog.cancel() }
        .setOnCancelListener { onCancel() }
        .create()

    fun allowSave() {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = chosen() != null
    }
    boxes.values.forEach { box -> box.setOnCheckedChangeListener { _, _ -> allowSave() } }
    keys.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = allowSave()

        override fun onNothingSelected(parent: AdapterView<*>?) = allowSave()
    }
    dialog.setOnShowListener { allowSave() }
    return dialog
}
