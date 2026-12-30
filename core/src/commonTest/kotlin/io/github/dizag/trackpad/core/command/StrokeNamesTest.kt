package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.SystemCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StrokeNamesTest {
    private val all = Mods.CTRL or Mods.ALT or Mods.SHIFT or Mods.GUI

    @Test
    fun modifiersAreNamedAsOnAMac() {
        assertEquals("Ctrl+Option+Shift+Cmd+A", StrokeNames.name(KeyStroke(Keys.A, all), HostOs.MAC))
    }

    @Test
    fun modifiersAreNamedAsElsewhere() {
        assertEquals("Ctrl+Alt+Shift+Win+A", StrokeNames.name(KeyStroke(Keys.A, all), HostOs.WINDOWS))
        for (os in listOf(HostOs.LINUX_GNOME, HostOs.LINUX_KDE)) {
            assertEquals("Ctrl+Alt+Shift+Super+A", StrokeNames.name(KeyStroke(Keys.A, all), os))
        }
    }

    @Test
    fun onAKeyOfAMacAModifierIsASignThatHasToBeReadOut() {
        assertEquals(KeyCap("⌥", "Option"), StrokeNames.cap(Mods.ALT, HostOs.MAC))
        assertEquals(KeyCap("⌘", "Command"), StrokeNames.cap(Mods.GUI, HostOs.MAC))
        assertEquals(KeyCap("Ctrl"), StrokeNames.cap(Mods.CTRL, HostOs.MAC))
        assertEquals(KeyCap("Shift"), StrokeNames.cap(Mods.SHIFT, HostOs.MAC))
    }

    @Test
    fun elsewhereAModifierIsWrittenOnItsKeyWithItsName() {
        for (os in HostOs.entries - HostOs.MAC) for (mod in listOf(Mods.CTRL, Mods.ALT, Mods.SHIFT, Mods.GUI)) {
            assertEquals(KeyCap(StrokeNames.modifier(mod, os)), StrokeNames.cap(mod, os), "$os $mod")
        }
    }

    @Test
    fun modifiersAloneAreNamed() {
        assertEquals("Alt+Shift", StrokeNames.name(KeyStroke(0, Mods.ALT or Mods.SHIFT), HostOs.WINDOWS))
    }

    @Test
    fun keys() {
        fun key(usage: Int) = StrokeNames.name(KeyStroke(usage), HostOs.MAC)
        assertEquals("Z", key(Keys.Z))
        assertEquals("1", key(Keys.D1))
        assertEquals("0", key(Keys.D0))
        assertEquals("Space", key(Keys.SPACE))
        assertEquals("Tab", key(Keys.TAB))
        assertEquals("Caps Lock", key(Keys.CAPS_LOCK))
        assertEquals("F1", key(Keys.F1))
        assertEquals("F12", key(Keys.F12))
        assertEquals("←", key(Keys.LEFT_ARROW))
        assertEquals("Page Down", key(Keys.PAGE_DOWN))
        assertEquals("[", key(Keys.LEFT_BRACKET))
    }

    @Test
    fun everyPickableKeyAndEveryDefaultHasAName() {
        assertEquals(StrokeNames.keys.size, StrokeNames.keys.map { StrokeNames.name(KeyStroke(it), HostOs.MAC) }.toSet().size)
        for (os in HostOs.entries) for (command in SystemCommand.entries) {
            val stroke = CommandTable().stroke(os, command, emptyMap())
            assertTrue(stroke.usage == 0 || stroke.usage in StrokeNames.keys, "$os $command")
        }
    }

    @Test
    fun aCombinationIsModifiersAKeyOrBoth() {
        assertEquals(KeyStroke(Keys.K, Mods.CTRL), combination(Mods.CTRL, Keys.K))
        assertEquals(KeyStroke(Keys.F5), combination(0, Keys.F5))
        assertEquals(KeyStroke(0, Mods.GUI), combination(Mods.GUI, 0))
    }

    @Test
    fun anEmptyCombinationIsNone() {
        assertNull(combination(0, 0))
    }
}
