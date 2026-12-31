package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.HostId

/** A device paired with the phone. */
data class BondedDevice(val host: HostId, val name: String, val kind: DeviceKind)

/** The devices paired with the phone. Needs the connect permission. */
fun interface BondedDevices {
    fun bonded(): List<BondedDevice>
}

/** Keeps the last computer between processes. */
interface HostMemory {
    fun recall(): HostId?

    fun remember(host: HostId)
}

/** Says which computer to connect to, if any. */
fun interface HostPicker {
    /** [preferred] is the one already meant in this process; it comes first while it is bonded. */
    fun pick(preferred: HostId?): HostId?
}

/**
 * The preferred computer, else the remembered one, else the only paired computer.
 * One that is no longer bonded is passed over. A television is never chosen before it has been connected once.
 */
class HostChoice(
    private val permission: ConnectPermission,
    private val devices: BondedDevices,
    private val memory: HostMemory,
) : HostPicker {
    override fun pick(preferred: HostId?): HostId? {
        if (!permission.canConnect()) return null
        val bonded = devices.bonded()
        return listOfNotNull(preferred, memory.recall()).firstOrNull { wanted -> bonded.any { it.host == wanted } }
            ?: bonded.singleOrNull { it.kind == DeviceKind.COMPUTER }?.host
    }
}
