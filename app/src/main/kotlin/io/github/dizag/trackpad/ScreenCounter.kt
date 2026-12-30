package io.github.dizag.trackpad

import android.app.Activity

/**
 * Says when the first screen appears and when the last one is gone. A screen that is only
 * being recreated (rotation) does not count as gone.
 */
class ScreenCounter(
    private val onFirst: () -> Unit,
    private val onNone: () -> Unit,
) : ScreenCallbacks {
    private var open = 0
    private var recreating = 0

    override fun onActivityStarted(activity: Activity) = started()

    override fun onActivityStopped(activity: Activity) = stopped(activity.isChangingConfigurations)

    fun started() {
        if (recreating > 0) {
            recreating--
        } else if (open++ == 0) {
            onFirst()
        }
    }

    fun stopped(changingConfigurations: Boolean) {
        if (changingConfigurations) {
            recreating++
        } else if (--open == 0) {
            onNone()
        }
    }
}
