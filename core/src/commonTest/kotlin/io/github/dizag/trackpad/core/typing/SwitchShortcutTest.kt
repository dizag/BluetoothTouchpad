package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class SwitchShortcutTest {
    @Test
    fun theOfferedWaysToSwitch() {
        assertEquals(
            listOf(
                LanguageSwitch.Manual,
                LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.GUI)),
                LanguageSwitch.Toggle(KeyStroke(0, Mods.ALT or Mods.SHIFT)),
                LanguageSwitch.Toggle(KeyStroke(0, Mods.CTRL or Mods.SHIFT)),
                LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.CTRL)),
                LanguageSwitch.Toggle(KeyStroke(Keys.CAPS_LOCK)),
            ),
            SwitchShortcut.entries.map { it.switch },
        )
    }
}
