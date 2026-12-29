package io.github.dizag.trackpad.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import io.github.dizag.trackpad.R

/** The system will not ask again, so the way is through the app's page in its settings. */
fun showPermissionRefused(activity: Activity) {
    AlertDialog.Builder(activity)
        .setMessage(R.string.permission_refused)
        .setPositiveButton(R.string.open_app_settings) { _, _ ->
            val page = Uri.fromParts("package", activity.packageName, null)
            activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
        }
        .setNegativeButton(R.string.not_now, null)
        .show()
}
