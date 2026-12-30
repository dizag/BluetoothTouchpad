package io.github.dizag.trackpad.bluetooth

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.hid.HostId

/** [RadioLinks] from the system's broadcasts about classic Bluetooth links. */
class AndroidRadioLinks(
    private val context: Context,
    private val core: TaskQueue,
) : RadioLinks {
    override fun watch(onChange: (host: HostId, up: Boolean) -> Unit): Cancellable {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.isLowEnergy()) return
                val host = HostId(intent.device()?.address ?: return)
                val up = intent.action == BluetoothDevice.ACTION_ACL_CONNECTED
                core.post { onChange(host, up) }
            }
        }
        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        context.registerReceiver(receiver, filter)
        return object : Cancellable {
            override fun cancel() = context.unregisterReceiver(receiver)
        }
    }

    /** Before Android 13 the system does not say which kind of link it was. */
    private fun Intent.isLowEnergy() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        getIntExtra(BluetoothDevice.EXTRA_TRANSPORT, BluetoothDevice.TRANSPORT_AUTO) == BluetoothDevice.TRANSPORT_LE

    private fun Intent.device(): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
}
