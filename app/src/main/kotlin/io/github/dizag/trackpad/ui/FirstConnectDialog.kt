package io.github.dizag.trackpad.ui

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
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
        offeredLayouts,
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
                    finerWheel = true,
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
