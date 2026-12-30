package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.LanguageSwitch

/** A way of switching as it is offered to the user. */
sealed interface SwitchChoice {
    data class Preset(val shortcut: SwitchShortcut) : SwitchChoice

    /** A combination of the user's own that goes to the next language. */
    data object Own : SwitchChoice

    /** A combination of its own to Bulgarian. */
    data object Direct : SwitchChoice

    companion object {
        fun of(switch: LanguageSwitch): SwitchChoice {
            if (switch is LanguageSwitch.Direct) return Direct
            return SwitchShortcut.entries.find { it.switch == switch }?.let(::Preset) ?: Own
        }
    }
}
