package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.ProfileEditor
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScreenComputersTest {
    private val pc = ComputerProfile(HostId("BB"), "PC", HostOs.WINDOWS)
    private val mac = ComputerProfile(HostId("AA"), "mac", HostOs.MAC)
    private val stored = mutableListOf(pc)

    private val posted = ArrayDeque<() -> Unit>()
    private val queue = object : TaskQueue {
        override fun post(block: () -> Unit) {
            posted.add(block)
        }
    }
    private val editor = object : ProfileEditor {
        override fun edit(id: HostId, change: (ComputerProfile) -> ComputerProfile) {
            stored.replaceAll { if (it.id == id) change(it) else it }
        }

        override fun forget(id: HostId) {
            stored.removeAll { it.id == id }
        }
    }
    private val computers = ScreenComputers(queue, Executor { it.run() }, { editor }) { stored.toList() }
    private val seen = mutableListOf<List<ComputerProfile>?>()
    private val observer: (List<ComputerProfile>?) -> Unit = { seen.add(it) }

    private fun run() {
        while (posted.isNotEmpty()) posted.removeFirst()()
    }

    @Test
    fun theListIsReadOnTheQueueNotOnTheScreen() {
        computers.observe(observer)
        assertEquals(listOf<List<ComputerProfile>?>(null), seen)
        run()
        assertEquals(listOf(null, listOf(pc)), seen)
    }

    @Test
    fun anEditAndAForgetShowTheirResult() {
        computers.observe(observer)
        run()
        computers.edit(pc.id) { it.copy(name = "New") }
        assertEquals(2, seen.size)
        run()
        assertEquals(listOf(pc.copy(name = "New")), seen.last())
        computers.forget(pc.id)
        run()
        assertEquals(emptyList(), seen.last())
    }

    @Test
    fun aScreenThatStoppedHearsNoMore() {
        computers.observe(observer)
        computers.stopObserving(observer)
        run()
        assertEquals(1, seen.size)
    }

    @Test
    fun theConnectedComputerComesFirstThenByName() {
        val zed = ComputerProfile(HostId("CC"), "Zed", HostOs.MAC)
        assertEquals(listOf(zed, mac, pc), ordered(listOf(pc, zed, mac), zed.id))
        assertEquals(listOf(mac, pc, zed), ordered(listOf(pc, zed, mac), null))
    }

    @Test
    fun onlyAConnectedComputerThatIsKnownToHaveNoProfileIsAskedAbout() {
        val toPc = LinkState.Connected(pc.id, "PC")
        val toNew = LinkState.Connected(HostId("CC"), "New")
        assertEquals(toNew, withoutProfile(toNew, listOf(pc)))
        assertNull(withoutProfile(toPc, listOf(pc)))
        assertNull(withoutProfile(toNew, null))
        assertNull(withoutProfile(LinkState.Waiting, listOf(pc)))
    }

    @Test
    fun theProfileInUseIsTheOneOfTheConnectedComputer() {
        val toPc = LinkState.Connected(pc.id, "PC")
        assertEquals(pc, connectedProfile(toPc, listOf(mac, pc)))
        assertNull(connectedProfile(toPc, listOf(mac)))
        assertNull(connectedProfile(toPc, null))
        assertNull(connectedProfile(LinkState.Waiting, listOf(pc)))
    }
}
