package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals

class OfferedComputersTest {
    private val mac = PairedComputer(HostId("AA"), "mac")
    private val pc = PairedComputer(HostId("BB"), "PC")

    @Test
    fun onlyThoseWithoutAProfileAreOfferedByName() {
        val known = listOf(ComputerProfile(HostId("CC"), "Known", HostOs.MAC))
        val all = listOf(pc, PairedComputer(HostId("CC"), "Known"), mac)
        assertEquals(listOf(mac, pc), offered(all, known, LinkState.Waiting))
        assertEquals(listOf(mac, pc), offered(all, known, null))
    }

    @Test
    fun theConnectedOneIsNotOffered() {
        assertEquals(listOf(pc), offered(listOf(mac, pc), emptyList(), LinkState.Connected(mac.host, "mac")))
    }

    @Test
    fun nothingIsOfferedBeforeTheProfilesAreRead() {
        assertEquals(emptyList(), offered(listOf(mac), null, LinkState.Waiting))
    }
}
