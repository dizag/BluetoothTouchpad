package io.github.dizag.trackpad.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.hid.EncodedReport
import io.github.dizag.trackpad.core.hid.HidDescriptor
import io.github.dizag.trackpad.core.hid.HostId
import java.util.concurrent.Executor

/**
 * [HidRadio] on the Android Bluetooth API. [LinkController] opens a profile
 * only after [availability] has said that the permission is there.
 */
@SuppressLint("MissingPermission")
class AndroidHidRadio(
    private val context: Context,
    private val core: TaskQueue,
    private val permission: ConnectPermission,
    private val reports: HostReports,
) : HidRadio {
    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    override fun availability(): Availability = when {
        adapter == null -> Availability.NO_ADAPTER
        !permission.canConnect() -> Availability.NO_PERMISSION
        !adapter.isEnabled -> Availability.OFF
        else -> Availability.READY
    }

    override fun watchPower(onPower: (Boolean) -> Unit): Cancellable {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val on = when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                    BluetoothAdapter.STATE_ON -> true
                    BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> false
                    else -> return
                }
                core.post { onPower(on) }
            }
        }
        context.registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        return object : Cancellable {
            override fun cancel() = context.unregisterReceiver(receiver)
        }
    }

    override fun open(events: HidEvents): HidProfile? {
        val adapter = adapter ?: return null
        val profile = Profile(adapter, events)
        val asked = adapter.getProfileProxy(context, profile.service, BluetoothProfile.HID_DEVICE)
        return if (asked) profile else null
    }

    /** All fields are used on the core thread only. */
    private inner class Profile(
        private val adapter: BluetoothAdapter,
        private val events: HidEvents,
    ) : HidProfile {
        private var proxy: BluetoothHidDevice? = null
        private var closed = false

        /** Unregistering acts on the whole app, so only a profile that asked to register may do it. */
        private var asked = false

        val service = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, connected: BluetoothProfile) = core.post {
                val device = connected as BluetoothHidDevice
                if (closed) {
                    closeProxy(device)
                } else {
                    proxy = device
                    events.onReady()
                }
            }

            override fun onServiceDisconnected(profile: Int) = core.post {
                if (!closed) events.onLost()
            }
        }

        override fun register(): Boolean {
            val name = context.getString(R.string.app_name)
            val sdp = BluetoothHidDeviceAppSdpSettings(
                name,
                name,
                name,
                BluetoothHidDevice.SUBCLASS1_COMBO,
                HidDescriptor.build(fineScroll = true),
            )
            val onCore = Executor { task -> core.post { task.run() } }
            val device = proxy ?: return false
            asked = true
            return device.registerApp(sdp, null, null, onCore, callback)
        }

        override fun connect(host: HostId): Boolean = proxy?.connect(device(host)) ?: false

        override fun unregister() {
            proxy?.unregisterApp()
        }

        override fun disconnect(host: HostId): Boolean = proxy?.disconnect(device(host)) ?: false

        override fun send(host: HostId, report: EncodedReport): Boolean =
            proxy?.sendReport(device(host), report.id, report.data) ?: false

        override fun close() {
            closed = true
            proxy?.let {
                if (asked) it.unregisterApp()
                closeProxy(it)
            }
            proxy = null
        }

        private fun closeProxy(device: BluetoothHidDevice) {
            adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, device)
        }

        private fun device(host: HostId): BluetoothDevice = adapter.getRemoteDevice(host.address)

        private val callback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                events.onRegistration(registered)
            }

            override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
                val phase = when (state) {
                    BluetoothProfile.STATE_CONNECTING -> ConnectionPhase.CONNECTING
                    BluetoothProfile.STATE_CONNECTED -> ConnectionPhase.CONNECTED
                    BluetoothProfile.STATE_DISCONNECTED -> ConnectionPhase.DISCONNECTED
                    else -> return
                }
                events.onConnection(HostId(device.address), device.name ?: device.address, phase)
            }

            override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
                if (closed) return
                val data = reportType(type)?.let { reports.get(it, id.toInt()) }
                if (data == null) {
                    proxy?.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                    return
                }
                val size = if (bufferSize > 0) minOf(bufferSize, data.size) else data.size
                proxy?.replyReport(device, type, id, data.copyOf(size))
            }

            override fun onSetReport(device: BluetoothDevice, type: Byte, id: Byte, data: ByteArray) {
                if (closed) return
                val taken = reportType(type)?.let { reports.set(it, id.toInt(), data) } ?: false
                proxy?.reportError(
                    device,
                    if (taken) BluetoothHidDevice.ERROR_RSP_SUCCESS else BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID,
                )
            }

            /** An output report sent over the interrupt channel; it takes no answer. */
            override fun onInterruptData(device: BluetoothDevice, reportId: Byte, data: ByteArray) {
                if (!closed) reports.set(ReportType.OUTPUT, reportId.toInt(), data)
            }
        }
    }

    private fun reportType(type: Byte): ReportType? = when (type) {
        BluetoothHidDevice.REPORT_TYPE_INPUT -> ReportType.INPUT
        BluetoothHidDevice.REPORT_TYPE_OUTPUT -> ReportType.OUTPUT
        BluetoothHidDevice.REPORT_TYPE_FEATURE -> ReportType.FEATURE
        else -> null
    }
}
