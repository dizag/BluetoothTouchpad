package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** What the events of the strip do. */
class StripControls(
    private val dictation: DictationActions,
    private val micGranted: () -> Boolean,
    private val requestMic: () -> Unit,
    private val openSettings: () -> Unit,
) : StripListener {
    /** Without the permission the press only asks for it. */
    override fun talkDown(spoken: SpokenLanguage) {
        if (micGranted()) dictation.press(spoken) else requestMic()
    }

    override fun talkUp(spoken: SpokenLanguage) = dictation.release(spoken)

    override fun talkCancelled(spoken: SpokenLanguage) = dictation.cancel(spoken)

    override fun swipedLeft() = dictation.undo()

    override fun swipedRight() = dictation.retype()

    override fun held() = openSettings()

    override fun tapped() = dictation.enter()
}
