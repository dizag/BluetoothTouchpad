package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.audio.MicPermission
import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.ports.Observed

/** What the screen needs from the application for dictation. */
interface DictationHost {
    /** May be called from the screen's thread. */
    val dictation: DictationActions
    val dictationStatus: Observed<DictationNote?>
    val mic: MicPermission
}
