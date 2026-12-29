package io.github.dizag.trackpad.audio

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager

/** The permission to use the microphone, as a screen sees it. */
interface MicPermission {
    fun isGranted(): Boolean

    fun request(activity: Activity)

    /** Continues after the user answered a permission question, this one or another. */
    fun onPermissionResult(requestCode: Int, grantResults: IntArray)
}

/** Asks for the microphone and tells [onRefused] when the answer is no. */
class MicAccess(private val context: Context, private val onRefused: () -> Unit) : MicPermission {
    override fun isGranted(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun request(activity: Activity) =
        activity.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MICROPHONE)

    override fun onPermissionResult(requestCode: Int, grantResults: IntArray) {
        // No results means the question was interrupted, which is not a no.
        val answer = grantResults.firstOrNull() ?: return
        if (requestCode == REQUEST_MICROPHONE && answer != PackageManager.PERMISSION_GRANTED) onRefused()
    }

    private companion object {
        /** 1 and 2 are taken by Bluetooth. */
        const val REQUEST_MICROPHONE = 3
    }
}
