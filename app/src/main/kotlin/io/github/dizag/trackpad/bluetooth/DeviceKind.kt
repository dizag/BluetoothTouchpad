package io.github.dizag.trackpad.bluetooth

import android.bluetooth.BluetoothClass

/** What a paired device is, as far as this app cares. */
enum class DeviceKind { COMPUTER, TELEVISION, OTHER }

private val TELEVISIONS = setOf(
    BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER,
    BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR,
)

private const val MAJOR_CLASS_BITS = 0x1F00

/** The kind behind the Bluetooth [deviceClass] a device gives; null when it gives none. */
fun deviceKind(deviceClass: Int?): DeviceKind = when {
    deviceClass == null -> DeviceKind.OTHER
    deviceClass and MAJOR_CLASS_BITS == BluetoothClass.Device.Major.COMPUTER -> DeviceKind.COMPUTER
    deviceClass in TELEVISIONS -> DeviceKind.TELEVISION
    else -> DeviceKind.OTHER
}
