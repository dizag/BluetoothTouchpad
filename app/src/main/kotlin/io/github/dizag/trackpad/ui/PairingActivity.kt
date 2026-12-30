package io.github.dizag.trackpad.ui

import android.content.Intent

/** A screen that can pair a computer: it takes the answers of the system to the link. */
abstract class PairingActivity : TranslatedActivity() {
    private val host get() = application as PairingHost

    // The permission may have been given in the phone's settings in the meantime.
    override fun onResume() {
        super.onResume()
        host.retryLink()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        host.pairing.onActivityResult(requestCode, resultCode)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        host.retryLink()
        val canPair = host.pairing.onPermissionResult(this, requestCode)
        // No answers at all means the question was interrupted, not refused.
        if (!canPair && grantResults.isNotEmpty()) showPermissionRefused(this)
    }
}
