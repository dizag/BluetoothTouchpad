package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.SystemCommand
import io.github.dizag.trackpad.core.profile.SystemCommand.BACK
import io.github.dizag.trackpad.core.profile.SystemCommand.DESKTOP_LEFT
import io.github.dizag.trackpad.core.profile.SystemCommand.DESKTOP_RIGHT
import io.github.dizag.trackpad.core.profile.SystemCommand.FORWARD
import io.github.dizag.trackpad.core.profile.SystemCommand.OVERVIEW
import io.github.dizag.trackpad.core.profile.SystemCommand.SHOW_DESKTOP
import io.github.dizag.trackpad.core.profile.SystemCommand.ZOOM_IN
import io.github.dizag.trackpad.core.profile.SystemCommand.ZOOM_OUT
import kotlin.test.Test
import kotlin.test.assertEquals

class CommandTableTest {
    private val table = CommandTable()

    private fun assertRow(c: SystemCommand, mac: KeyStroke, windows: KeyStroke, gnome: KeyStroke, kde: KeyStroke) {
        assertEquals(mac, table.stroke(HostOs.MAC, c, emptyMap()), "$c on MAC")
        assertEquals(windows, table.stroke(HostOs.WINDOWS, c, emptyMap()), "$c on WINDOWS")
        assertEquals(gnome, table.stroke(HostOs.LINUX_GNOME, c, emptyMap()), "$c on LINUX_GNOME")
        assertEquals(kde, table.stroke(HostOs.LINUX_KDE, c, emptyMap()), "$c on LINUX_KDE")
    }

    @Test
    fun aTelevisionGoesHomeAndBack() {
        val home = KeyStroke(Keys.ENTER, Mods.GUI)
        assertEquals(home, table.stroke(HostOs.ANDROID_TV, OVERVIEW, emptyMap()))
        assertEquals(home, table.stroke(HostOs.ANDROID_TV, SHOW_DESKTOP, emptyMap()))
        assertEquals(KeyStroke(Keys.BACKSPACE, Mods.CTRL or Mods.ALT), table.stroke(HostOs.ANDROID_TV, BACK, emptyMap()))
        assertEquals(KeyStroke(Keys.EQUAL, Mods.CTRL), table.stroke(HostOs.ANDROID_TV, ZOOM_IN, emptyMap()))
    }

    @Test
    fun everyCellOfTheTable() {
        assertRow(
            DESKTOP_LEFT,
            KeyStroke(Keys.LEFT_ARROW, Mods.CTRL),
            KeyStroke(Keys.LEFT_ARROW, Mods.CTRL or Mods.GUI),
            KeyStroke(Keys.PAGE_UP, Mods.GUI),
            KeyStroke(Keys.LEFT_ARROW, Mods.CTRL or Mods.GUI),
        )
        assertRow(
            DESKTOP_RIGHT,
            KeyStroke(Keys.RIGHT_ARROW, Mods.CTRL),
            KeyStroke(Keys.RIGHT_ARROW, Mods.CTRL or Mods.GUI),
            KeyStroke(Keys.PAGE_DOWN, Mods.GUI),
            KeyStroke(Keys.RIGHT_ARROW, Mods.CTRL or Mods.GUI),
        )
        assertRow(
            OVERVIEW,
            KeyStroke(Keys.UP_ARROW, Mods.CTRL),
            KeyStroke(Keys.TAB, Mods.GUI),
            KeyStroke(0, Mods.GUI),
            KeyStroke(Keys.W, Mods.GUI),
        )
        assertRow(
            SHOW_DESKTOP,
            KeyStroke(Keys.F11),
            KeyStroke(Keys.D, Mods.GUI),
            KeyStroke(Keys.D, Mods.GUI),
            KeyStroke(Keys.D, Mods.GUI),
        )
        assertRow(
            BACK,
            KeyStroke(Keys.LEFT_BRACKET, Mods.GUI),
            KeyStroke(Keys.LEFT_ARROW, Mods.ALT),
            KeyStroke(Keys.LEFT_ARROW, Mods.ALT),
            KeyStroke(Keys.LEFT_ARROW, Mods.ALT),
        )
        assertRow(
            FORWARD,
            KeyStroke(Keys.RIGHT_BRACKET, Mods.GUI),
            KeyStroke(Keys.RIGHT_ARROW, Mods.ALT),
            KeyStroke(Keys.RIGHT_ARROW, Mods.ALT),
            KeyStroke(Keys.RIGHT_ARROW, Mods.ALT),
        )
        assertRow(
            ZOOM_IN,
            KeyStroke(Keys.EQUAL, Mods.GUI),
            KeyStroke(Keys.EQUAL, Mods.CTRL),
            KeyStroke(Keys.EQUAL, Mods.CTRL),
            KeyStroke(Keys.EQUAL, Mods.CTRL),
        )
        assertRow(
            ZOOM_OUT,
            KeyStroke(Keys.MINUS, Mods.GUI),
            KeyStroke(Keys.MINUS, Mods.CTRL),
            KeyStroke(Keys.MINUS, Mods.CTRL),
            KeyStroke(Keys.MINUS, Mods.CTRL),
        )
    }

    @Test
    fun overrideWins() {
        val own = KeyStroke(Keys.F3)
        val overrides = mapOf(OVERVIEW to own)
        assertEquals(own, table.stroke(HostOs.MAC, OVERVIEW, overrides))
        assertEquals(KeyStroke(Keys.F11), table.stroke(HostOs.MAC, SHOW_DESKTOP, overrides))
    }
}
