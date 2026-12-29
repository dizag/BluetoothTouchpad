package io.github.dizag.trackpad.ui

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.typing.LayoutId
import io.github.dizag.trackpad.core.typing.SwitchShortcut

/**
 * Asks what a new computer is. Shows and reports only: [onSave] gets the profile chosen,
 * [onClose] hears that the user closed it without one. Dismissing it from code tells neither.
 */
fun firstConnectDialog(
    context: Context,
    computer: LinkState.Connected,
    onSave: (ComputerProfile) -> Unit,
    onClose: () -> Unit,
): AlertDialog {
    val builder = AlertDialog.Builder(context)
    val content = LayoutInflater.from(builder.context).inflate(R.layout.dialog_first_connect, null)
    val systems = Choices(content.findViewById(R.id.systems), HostOs.entries, HostOs.MAC) {
        context.getString(label(it))
    }
    val layouts = Choices(
        content.findViewById(R.id.layouts),
        listOf(LayoutId.PHONETIC_TRADITIONAL, LayoutId.PHONETIC_NEW, LayoutId.BDS),
        LayoutId.PHONETIC_TRADITIONAL,
    ) { context.getString(label(it)) }
    val switches = Choices(content.findViewById(R.id.switches), SwitchShortcut.entries, SwitchShortcut.MANUAL) {
        context.getString(label(it, systems.chosen))
    }
    // The names of the keys depend on the system.
    systems.onChange { switches.relabel() }

    val dialog = builder
        .setTitle(context.getString(R.string.first_connect_title, computer.name))
        .setView(content)
        .setPositiveButton(R.string.save) { _, _ ->
            onSave(
                ComputerProfile(
                    computer.host,
                    computer.name,
                    systems.chosen,
                    layouts.chosen,
                    switches.chosen.switch,
                ),
            )
        }
        .setNegativeButton(R.string.not_now) { dialog, _ -> dialog.cancel() }
        .setOnCancelListener { onClose() }
        .create()
    // A finger meant for the trackpad must not close it.
    dialog.setCanceledOnTouchOutside(false)
    return dialog
}

/** One radio button for each of [values]; one is always chosen. */
private class Choices<T>(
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

    fun relabel() = buttons.forEach { (button, value) -> button.text = label(value) }

    fun onChange(action: () -> Unit) = group.setOnCheckedChangeListener { _, _ -> action() }
}

private fun label(os: HostOs) = when (os) {
    HostOs.MAC -> R.string.os_mac
    HostOs.WINDOWS -> R.string.os_windows
    HostOs.LINUX_GNOME -> R.string.os_linux_gnome
    HostOs.LINUX_KDE -> R.string.os_linux_kde
}

private fun label(layout: LayoutId) = when (layout) {
    LayoutId.PHONETIC_TRADITIONAL -> R.string.layout_phonetic_traditional
    LayoutId.PHONETIC_NEW -> R.string.layout_phonetic_new
    LayoutId.BDS -> R.string.layout_bds
}

private fun label(shortcut: SwitchShortcut, os: HostOs) = when (shortcut) {
    SwitchShortcut.MANUAL -> R.string.switch_manual
    SwitchShortcut.GUI_SPACE -> if (os == HostOs.MAC) R.string.switch_cmd_space else R.string.switch_win_space
    SwitchShortcut.ALT_SHIFT -> R.string.switch_alt_shift
    SwitchShortcut.CTRL_SHIFT -> R.string.switch_ctrl_shift
    SwitchShortcut.CTRL_SPACE -> R.string.switch_ctrl_space
    SwitchShortcut.CAPS_LOCK -> R.string.switch_caps_lock
}
