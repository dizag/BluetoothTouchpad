package io.github.dizag.trackpad.bluetooth

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** What a screen needs in order to show this phone to a new computer. */
interface Pairing {
    /** Asks for the missing permissions, or makes the phone visible if none are missing. */
    fun begin(activity: Activity)

    /**
     * Continues after the user answered the permission question. False if the permission is
     * refused for good, so that [begin] can do nothing more.
     */
    fun onPermissionResult(activity: Activity, requestCode: Int): Boolean

    /** Continues after the user answered the question about visibility. */
    fun onActivityResult(requestCode: Int, resultCode: Int)
}

/** Whether a connection to a computer is allowed. */
fun interface ConnectPermission {
    fun canConnect(): Boolean
}

/**
 * The Bluetooth permissions and the system question about visibility. While the phone is visible
 * [reconnecting] is paused: calling another computer would get in the way of the new one.
 */
class BluetoothAccess(
    private val context: Context,
    private val reconnecting: ReconnectPause,
) : Pairing, ConnectPermission {
    override fun canConnect(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || granted(Manifest.permission.BLUETOOTH_CONNECT)

    override fun begin(activity: Activity) {
        val missing = missing()
        if (missing.isEmpty()) {
            makeDiscoverable(activity)
        } else {
            activity.requestPermissions(missing.toTypedArray(), REQUEST_PERMISSIONS)
        }
    }

    override fun onPermissionResult(activity: Activity, requestCode: Int): Boolean {
        if (requestCode != REQUEST_PERMISSIONS) return true
        val missing = missing()
        if (missing.isEmpty()) {
            makeDiscoverable(activity)
            return true
        }
        // The system would still explain and ask once more.
        return missing.any(activity::shouldShowRequestPermissionRationale)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int) {
        if (requestCode != REQUEST_DISCOVERABLE) return
        // The visible time starts with the answer, not with the question.
        if (resultCode == Activity.RESULT_CANCELED) reconnecting.resume() else pauseReconnecting()
    }

    private fun pauseReconnecting() = reconnecting.pause(DISCOVERABLE_SECONDS * 1000L)

    private fun missing(): List<String> = PERMISSIONS.filterNot(::granted)

    private fun granted(permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun makeDiscoverable(activity: Activity) {
        val request = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_SECONDS)
        pauseReconnecting()
        // Started for a result so that the system knows which app asks.
        activity.startActivityForResult(request, REQUEST_DISCOVERABLE)
    }

    companion object {
        /** The runtime permissions of this Android version; before 12 there are none. */
        val PERMISSIONS: Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
            } else {
                emptyArray()
            }

        private const val REQUEST_PERMISSIONS = 1
        private const val REQUEST_DISCOVERABLE = 2
        private const val DISCOVERABLE_SECONDS = 120
    }
}
