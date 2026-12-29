package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId

data class PairedComputer(val host: HostId, val name: String)

/** The computers paired with the phone; none while that may not be known. */
fun interface PairedComputers {
    fun paired(): List<PairedComputer>
}

/** Those of the bonded [devices] that are computers. */
class BondedComputers(
    private val permission: ConnectPermission,
    private val devices: BondedDevices,
) : PairedComputers {
    override fun paired(): List<PairedComputer> {
        if (!permission.canConnect()) return emptyList()
        return devices.bonded().filter { it.isComputer }.map { PairedComputer(it.host, it.name) }
    }
}
