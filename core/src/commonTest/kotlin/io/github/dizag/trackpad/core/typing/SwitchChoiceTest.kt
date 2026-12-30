package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import kotlin.test.Test
import kotlin.test.assertEquals

class SwitchChoiceTest {
    @Test
    fun aStoredValueThatMatchesAPresetIsThatPreset() {
        for (preset in SwitchShortcut.entries) {
            assertEquals(SwitchChoice.Preset(preset), SwitchChoice.of(preset.switch))
        }
    }

    @Test
    fun anyOtherToggleIsTheUsersOwn() {
        val own = LanguageSwitch.Toggle(KeyStroke(Keys.K, Mods.CTRL))
        assertEquals(SwitchChoice.Own, SwitchChoice.of(own))
    }

    @Test
    fun aDirectSwitchIsDirectEvenWithPresetKeys() {
        val direct = LanguageSwitch.Direct(KeyStroke(Keys.SPACE, Mods.CTRL), null)
        assertEquals(SwitchChoice.Direct, SwitchChoice.of(direct))
    }
}
