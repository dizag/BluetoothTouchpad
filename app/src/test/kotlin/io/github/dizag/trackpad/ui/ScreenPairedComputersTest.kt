package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ManualQueue
import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenPairedComputersTest {
    private val mac = PairedComputer(HostId("AA"), "mac")
    private val pc = PairedComputer(HostId("BB"), "PC")
    private val queue = ManualQueue()
    private var paired = listOf(mac)
    private val list = ScreenPairedComputers(queue, Executor { it.run() }) { paired }
    private val seen = mutableListOf<List<PairedComputer>>()
    private val observer: (List<PairedComputer>) -> Unit = { seen.add(it) }

    @Test
    fun theListIsReadOnTheQueueWhenAScreenStarts() {
        list.observe(observer)
        assertEquals(listOf(emptyList()), seen)
        queue.runAll()
        assertEquals(listOf(emptyList(), listOf(mac)), seen)
    }

    @Test
    fun aRefreshShowsWhatWasPairedSince() {
        list.observe(observer)
        queue.runAll()
        paired = listOf(mac, pc)
        list.refresh()
        queue.runAll()
        assertEquals(listOf(mac, pc), seen.last())
    }

    @Test
    fun aScreenThatStoppedHearsNoMore() {
        list.observe(observer)
        list.stopObserving(observer)
        queue.runAll()
        assertEquals(1, seen.size)
    }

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
