package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.typing.SwitchShortcut
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileLabelsTest {
    @Test
    fun `the keys of a preset are named as on the computer`() {
        assertEquals(R.string.switch_option_shift, label(SwitchShortcut.ALT_SHIFT, HostOs.MAC))
        assertEquals(R.string.switch_alt_shift, label(SwitchShortcut.ALT_SHIFT, HostOs.WINDOWS))
        assertEquals(R.string.switch_cmd_space, label(SwitchShortcut.GUI_SPACE, HostOs.MAC))
        assertEquals(R.string.switch_win_space, label(SwitchShortcut.GUI_SPACE, HostOs.WINDOWS))
        assertEquals(R.string.switch_super_space, label(SwitchShortcut.GUI_SPACE, HostOs.LINUX_GNOME))
        assertEquals(R.string.switch_super_space, label(SwitchShortcut.GUI_SPACE, HostOs.LINUX_KDE))
        assertEquals(R.string.switch_super_space, label(SwitchShortcut.GUI_SPACE, HostOs.ANDROID_TV))
    }
}
