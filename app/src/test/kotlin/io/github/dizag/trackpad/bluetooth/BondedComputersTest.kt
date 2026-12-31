package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId
import kotlin.test.Test
import kotlin.test.assertEquals

class BondedComputersTest {
    private var permitted = true
    private val computers = BondedComputers(
        permission = { permitted },
        devices = {
            check(permitted) { "the list may not be read without the permission" }
            listOf(
                BondedDevice(HostId("AA"), "Mac", DeviceKind.COMPUTER),
                BondedDevice(HostId("CC"), "Headphones", DeviceKind.OTHER),
                BondedDevice(HostId("DD"), "TV", DeviceKind.TELEVISION),
            )
        },
    )

    @Test
    fun `computers and televisions are listed and nothing else`() {
        assertEquals(
            listOf(PairedComputer(HostId("AA"), "Mac"), PairedComputer(HostId("DD"), "TV")),
            computers.paired(),
        )
    }

    @Test
    fun `without the permission there are none and the list is not read`() {
        permitted = false

        assertEquals(emptyList(), computers.paired())
    }
}
