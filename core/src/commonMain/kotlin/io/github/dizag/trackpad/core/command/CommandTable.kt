package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.SystemCommand

/** The default keys of every command on every system. */
class CommandTable {
    /** The user's own keys for [c], if any, else those of [os]. */
    fun stroke(os: HostOs, c: SystemCommand, overrides: Map<SystemCommand, KeyStroke>): KeyStroke =
        overrides[c] ?: when (os) {
            HostOs.MAC -> mac(c)
            HostOs.WINDOWS -> windows(c)
            HostOs.LINUX_GNOME -> gnome(c)
            HostOs.LINUX_KDE -> kde(c)
            HostOs.ANDROID_TV -> androidTv(c)
        }

    private fun mac(c: SystemCommand) = when (c) {
        SystemCommand.DESKTOP_LEFT -> KeyStroke(Keys.LEFT_ARROW, Mods.CTRL)
        SystemCommand.DESKTOP_RIGHT -> KeyStroke(Keys.RIGHT_ARROW, Mods.CTRL)
        SystemCommand.OVERVIEW -> KeyStroke(Keys.UP_ARROW, Mods.CTRL)
        SystemCommand.SHOW_DESKTOP -> KeyStroke(Keys.F11)
        SystemCommand.BACK -> KeyStroke(Keys.LEFT_BRACKET, Mods.GUI)
        SystemCommand.FORWARD -> KeyStroke(Keys.RIGHT_BRACKET, Mods.GUI)
        SystemCommand.ZOOM_IN -> KeyStroke(Keys.EQUAL, Mods.GUI)
        SystemCommand.ZOOM_OUT -> KeyStroke(Keys.MINUS, Mods.GUI)
    }

    private fun windows(c: SystemCommand) = when (c) {
        SystemCommand.DESKTOP_LEFT -> KeyStroke(Keys.LEFT_ARROW, Mods.CTRL or Mods.GUI)
        SystemCommand.DESKTOP_RIGHT -> KeyStroke(Keys.RIGHT_ARROW, Mods.CTRL or Mods.GUI)
        SystemCommand.OVERVIEW -> KeyStroke(Keys.TAB, Mods.GUI)
        SystemCommand.SHOW_DESKTOP -> KeyStroke(Keys.D, Mods.GUI)
        SystemCommand.BACK -> KeyStroke(Keys.LEFT_ARROW, Mods.ALT)
        SystemCommand.FORWARD -> KeyStroke(Keys.RIGHT_ARROW, Mods.ALT)
        SystemCommand.ZOOM_IN -> KeyStroke(Keys.EQUAL, Mods.CTRL)
        SystemCommand.ZOOM_OUT -> KeyStroke(Keys.MINUS, Mods.CTRL)
    }

    /** As Windows, except for the desktops and the overview. */
    private fun gnome(c: SystemCommand) = when (c) {
        SystemCommand.DESKTOP_LEFT -> KeyStroke(Keys.PAGE_UP, Mods.GUI)
        SystemCommand.DESKTOP_RIGHT -> KeyStroke(Keys.PAGE_DOWN, Mods.GUI)
        SystemCommand.OVERVIEW -> KeyStroke(0, Mods.GUI)
        else -> windows(c)
    }

    /** As Windows, except for the overview. */
    private fun kde(c: SystemCommand) = when (c) {
        SystemCommand.OVERVIEW -> KeyStroke(Keys.W, Mods.GUI)
        else -> windows(c)
    }

    /**
     * A television has a home screen in place of the windows and the desktop; the rest is as in Windows.
     * It goes back with Ctrl+Alt+Backspace: in Android 11 Escape does nothing by itself.
     */
    private fun androidTv(c: SystemCommand) = when (c) {
        SystemCommand.OVERVIEW, SystemCommand.SHOW_DESKTOP -> KeyStroke(Keys.ENTER, Mods.GUI)
        SystemCommand.BACK -> KeyStroke(Keys.BACKSPACE, Mods.CTRL or Mods.ALT)
        else -> windows(c)
    }
}
