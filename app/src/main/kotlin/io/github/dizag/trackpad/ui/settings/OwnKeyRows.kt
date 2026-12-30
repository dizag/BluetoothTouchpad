package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.CommandTable
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.SystemCommand

private typealias Overrides = Map<SystemCommand, KeyStroke>

/** The keys behind the gestures. [onChange] gets how the user's own ones change. */
fun ViewGroup.addOwnKeys(
    profile: ComputerProfile,
    dialog: ScreenDialog,
    onChange: ((Overrides) -> Overrides) -> Unit,
) {
    addHeading(R.string.own_keys)
    val table = CommandTable()
    SystemCommand.entries.forEach { command ->
        val own = profile.overrides[command]
        val inForce = table.stroke(profile.os, command, profile.overrides)
        val text = context.getString(
            if (own == null) R.string.key_row_default else R.string.key_row_own,
            context.getString(label(command)),
            StrokeNames.name(inForce, profile.os),
        )
        addLinkRow(text) {
            dialog.show {
                strokeDialog(context, label(command), inForce, profile.os, onSave = { stroke ->
                    onChange { it + (command to stroke) }
                })
            }
        }
        if (own != null) {
            val default = table.stroke(profile.os, command, emptyMap())
            val name = context.getString(label(command))
            val back = context.getString(R.string.key_default, name, StrokeNames.name(default, profile.os))
            addLinkRow(back) { onChange { it - command } }
        }
    }
}

private fun label(command: SystemCommand) = when (command) {
    SystemCommand.DESKTOP_LEFT -> R.string.command_desktop_left
    SystemCommand.DESKTOP_RIGHT -> R.string.command_desktop_right
    SystemCommand.OVERVIEW -> R.string.command_overview
    SystemCommand.SHOW_DESKTOP -> R.string.command_show_desktop
    SystemCommand.BACK -> R.string.command_back
    SystemCommand.FORWARD -> R.string.command_forward
    SystemCommand.ZOOM_IN -> R.string.command_zoom_in
    SystemCommand.ZOOM_OUT -> R.string.command_zoom_out
}
