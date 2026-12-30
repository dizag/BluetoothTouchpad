package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.typing.SwitchChoice
import io.github.dizag.trackpad.core.typing.SwitchShortcut
import io.github.dizag.trackpad.ui.label

/**
 * How the computer changes its language. [onSwitch] gets a whole new way; [restore] shows the
 * stored one again when a choice is given up.
 */
fun ViewGroup.addSwitching(
    profile: ComputerProfile,
    dialog: ScreenDialog,
    restore: () -> Unit,
    onSwitch: (LanguageSwitch) -> Unit,
) {
    val os = profile.os
    val switch = profile.switch
    fun ask(title: Int, initial: KeyStroke?, chosen: (KeyStroke) -> LanguageSwitch) = dialog.show {
        val save = { stroke: KeyStroke ->
            val new = chosen(stroke)
            // Nothing changes when it is the stored one, so the old choice has to be shown again.
            if (new == switch) restore() else onSwitch(new)
        }
        strokeDialog(context, title, initial, os, save, restore)
    }

    val choices = SwitchShortcut.entries.map { SwitchChoice.Preset(it) } + SwitchChoice.Own + SwitchChoice.Direct
    val name = { choice: SwitchChoice ->
        context.getString(
            when (choice) {
                is SwitchChoice.Preset -> label(choice.shortcut, os)
                SwitchChoice.Own -> R.string.switch_own
                SwitchChoice.Direct -> R.string.switch_direct
            },
        )
    }
    addRadioRow(R.string.computer_switch, choices, SwitchChoice.of(switch), name) { choice ->
        when (choice) {
            is SwitchChoice.Preset -> onSwitch(choice.shortcut.switch)
            SwitchChoice.Own -> ask(R.string.switch_own, null) { LanguageSwitch.Toggle(it) }
            SwitchChoice.Direct ->
                ask(R.string.switch_to_bulgarian, null) { LanguageSwitch.Direct(it, back = null) }
        }
    }

    fun row(text: Int, stroke: KeyStroke?) = context.getString(
        text,
        stroke?.let { StrokeNames.name(it, os) } ?: context.getString(R.string.none),
    )
    if (switch is LanguageSwitch.Direct) {
        addLinkRow(row(R.string.to_bulgarian_row, switch.toBulgarian)) {
            ask(R.string.switch_to_bulgarian, switch.toBulgarian) { switch.copy(toBulgarian = it) }
        }
        addLinkRow(row(R.string.back_row, switch.back)) {
            ask(R.string.switch_back, switch.back) { switch.copy(back = it) }
        }
        if (switch.back != null) addLinkRow(R.string.no_back) { onSwitch(switch.copy(back = null)) }
    } else if (switch is LanguageSwitch.Toggle && SwitchChoice.of(switch) == SwitchChoice.Own) {
        addLinkRow(row(R.string.combination_row, switch.stroke)) {
            ask(R.string.switch_own, switch.stroke) { LanguageSwitch.Toggle(it) }
        }
    }
}
