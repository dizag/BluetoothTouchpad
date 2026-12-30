package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.LanguageSwitch

/** The common ways to switch, offered to the user. */
enum class SwitchShortcut(val switch: LanguageSwitch) {
    MANUAL(LanguageSwitch.Manual),

    /** Cmd+Space on a Mac: the same keys. */
    GUI_SPACE(LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.GUI))),
    ALT_SHIFT(LanguageSwitch.Toggle(KeyStroke(0, Mods.ALT or Mods.SHIFT))),
    CTRL_SHIFT(LanguageSwitch.Toggle(KeyStroke(0, Mods.CTRL or Mods.SHIFT))),
    CTRL_SPACE(LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.CTRL))),
    CAPS_LOCK(LanguageSwitch.Toggle(KeyStroke(Keys.CAPS_LOCK))),
}
