package io.github.dizag.trackpad.ui

import android.app.Activity
import io.github.dizag.trackpad.audio.MicPermission
import io.github.dizag.trackpad.core.dictation.DictationActions

/** What the events of the strip do on [activity]'s screen. */
class StripControls(
    private val activity: Activity,
    private val dictation: DictationActions,
    private val mic: MicPermission,
    private val openSettings: () -> Unit,
) : StripListener {
    /** Without the permission the press only asks for it. */
    override fun talkDown() {
        if (mic.isGranted()) dictation.press() else mic.request(activity)
    }

    override fun talkUp() = dictation.release()

    override fun swipedLeft() = dictation.undo()

    override fun swipedRight() = dictation.retype()

    override fun held() = openSettings()
}
