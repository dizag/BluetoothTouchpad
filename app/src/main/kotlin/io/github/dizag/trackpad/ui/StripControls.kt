package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationActions

/** What the events of the strip do. */
class StripControls(
    private val dictation: DictationActions,
    private val micGranted: () -> Boolean,
    private val requestMic: () -> Unit,
    private val openSettings: () -> Unit,
) : StripListener {
    /** Without the permission the press only asks for it. */
    override fun talkDown() {
        if (micGranted()) dictation.press() else requestMic()
    }

    override fun talkUp() = dictation.release()

    override fun swipedLeft() = dictation.undo()

    override fun swipedRight() = dictation.retype()

    override fun held() = openSettings()
}
