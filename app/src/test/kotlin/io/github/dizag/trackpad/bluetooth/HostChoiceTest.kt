package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HostChoiceTest {
    private val mac = HostId("AA")
    private val pc = HostId("BB")
    private val headphones = HostId("CC")
    private val tv = HostId("DD")

    private var permitted = true
    private var bonded = listOf<BondedDevice>()
    private val memory = FakeHostMemory()
    private val choice = HostChoice(
        permission = { permitted },
        devices = {
            check(permitted) { "the list may not be read without the permission" }
            bonded
        },
        memory = memory,
    )

    private fun computer(host: HostId) = BondedDevice(host, "computer", DeviceKind.COMPUTER)

    private fun other(host: HostId) = BondedDevice(host, "other", DeviceKind.OTHER)

    @Test
    fun `the remembered computer wins while it is bonded`() {
        bonded = listOf(computer(mac), computer(pc))
        memory.host = pc

        assertEquals(pc, choice.pick(preferred = null))
    }

    @Test
    fun `a remembered computer that is not bonded gives way to the only computer`() {
        bonded = listOf(computer(mac), other(headphones))
        memory.host = pc

        assertEquals(mac, choice.pick(preferred = null))
    }

    @Test
    fun `several computers and none remembered give none`() {
        bonded = listOf(computer(mac), computer(pc))

        assertNull(choice.pick(preferred = null))
    }

    @Test
    fun `headphones are never chosen`() {
        bonded = listOf(other(headphones))

        assertNull(choice.pick(preferred = null))
    }

    @Test
    fun `a television is not chosen by itself`() {
        bonded = listOf(BondedDevice(tv, "TV", DeviceKind.TELEVISION))

        assertNull(choice.pick(preferred = null))
    }

    @Test
    fun `a television does not stand in the way of the only computer`() {
        bonded = listOf(BondedDevice(tv, "TV", DeviceKind.TELEVISION), computer(mac))

        assertEquals(mac, choice.pick(preferred = null))
    }

    @Test
    fun `a remembered device that reached the link counts whatever its class`() {
        bonded = listOf(computer(mac), other(headphones))
        memory.host = headphones

        assertEquals(headphones, choice.pick(preferred = null))
    }

    @Test
    fun `the preferred computer comes before the remembered one only while bonded`() {
        bonded = listOf(computer(mac), computer(pc))
        memory.host = mac

        assertEquals(pc, choice.pick(preferred = pc))
        assertEquals(mac, choice.pick(preferred = headphones))
    }

    @Test
    fun `no permission gives none without reading the list`() {
        permitted = false
        memory.host = mac

        assertNull(choice.pick(preferred = mac))
    }
}
