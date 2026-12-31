package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.typing.LayoutProbe
import io.github.dizag.trackpad.core.typing.SwitchShortcut

/** The layouts in the order they are offered: the one the test numbers them in. */
internal val offeredLayouts = LayoutProbe.VARIANTS

internal fun label(os: HostOs) = when (os) {
    HostOs.MAC -> R.string.os_mac
    HostOs.WINDOWS -> R.string.os_windows
    HostOs.LINUX_GNOME -> R.string.os_linux_gnome
    HostOs.LINUX_KDE -> R.string.os_linux_kde
    HostOs.ANDROID_TV -> R.string.os_android_tv
}

internal fun label(layout: LayoutId) = when (layout) {
    LayoutId.PHONETIC_TRADITIONAL -> R.string.layout_phonetic_traditional
    LayoutId.PHONETIC_NEW -> R.string.layout_phonetic_new
    LayoutId.BDS -> R.string.layout_bds
}

internal fun label(shortcut: SwitchShortcut, os: HostOs) = when (shortcut) {
    SwitchShortcut.MANUAL -> R.string.switch_manual
    SwitchShortcut.GUI_SPACE -> when (os) {
        HostOs.MAC -> R.string.switch_cmd_space
        HostOs.WINDOWS -> R.string.switch_win_space
        HostOs.LINUX_GNOME, HostOs.LINUX_KDE, HostOs.ANDROID_TV -> R.string.switch_super_space
    }
    SwitchShortcut.ALT_SHIFT -> if (os == HostOs.MAC) R.string.switch_option_shift else R.string.switch_alt_shift
    SwitchShortcut.CTRL_SHIFT -> R.string.switch_ctrl_shift
    SwitchShortcut.CTRL_SPACE -> R.string.switch_ctrl_space
    SwitchShortcut.CAPS_LOCK -> R.string.switch_caps_lock
}
