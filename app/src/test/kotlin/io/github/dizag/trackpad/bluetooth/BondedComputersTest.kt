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
                BondedDevice(HostId("AA"), "Mac", isComputer = true),
                BondedDevice(HostId("CC"), "Headphones", isComputer = false),
            )
        },
    )

    @Test
    fun `only computers are listed`() {
        assertEquals(listOf(PairedComputer(HostId("AA"), "Mac")), computers.paired())
    }

    @Test
    fun `without the permission there are none and the list is not read`() {
        permitted = false

        assertEquals(emptyList(), computers.paired())
    }
}
