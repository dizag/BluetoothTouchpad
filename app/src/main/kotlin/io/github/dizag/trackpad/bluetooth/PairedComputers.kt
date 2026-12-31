package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId

/** Something to work on with the phone: a computer or a television. */
data class PairedComputer(val host: HostId, val name: String)

/** The computers and televisions paired with the phone; none while that may not be known. */
fun interface PairedComputers {
    fun paired(): List<PairedComputer>
}

/** Those of the bonded [devices] that may take a mouse and a keyboard. */
class BondedComputers(
    private val permission: ConnectPermission,
    private val devices: BondedDevices,
) : PairedComputers {
    override fun paired(): List<PairedComputer> {
        if (!permission.canConnect()) return emptyList()
        return devices.bonded().filter { it.kind in USABLE }.map { PairedComputer(it.host, it.name) }
    }

    private companion object {
        val USABLE = setOf(DeviceKind.COMPUTER, DeviceKind.TELEVISION)
    }
}
