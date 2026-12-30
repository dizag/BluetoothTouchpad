package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.core.dictation.StatusSink
import io.github.dizag.trackpad.ports.Observed

/** The last note about dictation, for the screens; null before the first one. */
class DictationStatus(private val last: ScreenValue<DictationNote?>) : StatusSink, Observed<DictationNote?> by last {
    override fun show(note: DictationNote) = last.set(note)
}
