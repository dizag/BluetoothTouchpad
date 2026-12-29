package io.github.dizag.trackpad.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.content.Context
import io.github.dizag.trackpad.core.hid.HostId

/** The system's list of paired devices. */
class AndroidBondedDevices(context: Context) : BondedDevices {
    private val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter

    @SuppressLint("MissingPermission") // The port asks for the permission first.
    override fun bonded(): List<BondedDevice> = adapter?.bondedDevices.orEmpty().map {
        BondedDevice(
            host = HostId(it.address),
            name = it.name ?: it.address,
            isComputer = it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.COMPUTER,
        )
    }
}
