package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.command.KeyCap
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals

class ComputerLabelsTest {
    private var connected = true
    private val labels = ComputerLabels({ it.run() }) { connected }
    private val windows = ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS)
    private val mac = ComputerProfile(HostId("02"), "Mac", HostOs.MAC)

    private fun assertShown(os: HostOs, wordModifier: String) {
        assertEquals(os, labels.hostOs.value)
        assertEquals(wordModifier, labels.wordModifier.value.label)
    }

    @Test
    fun beforeAnyComputerTheAssumedOneIsShown() = assertShown(HostOs.ASSUMED, "⌥")

    @Test
    fun theComputerInForceIsShownWithItsOwnWordModifier() {
        labels.profileChanged(windows)
        assertShown(HostOs.WINDOWS, "Ctrl")
        labels.profileChanged(windows.copy(wordMod = Mods.ALT))
        assertEquals(KeyCap("Alt"), labels.wordModifier.value)
    }

    @Test
    fun aComputerThatGoesAwayLeavesItsLabelsUntilTheNext() {
        labels.profileChanged(windows)
        connected = false
        labels.profileChanged(mac)
        assertShown(HostOs.WINDOWS, "Ctrl")
        connected = true
        labels.profileChanged(mac)
        assertShown(HostOs.MAC, "⌥")
    }
}
