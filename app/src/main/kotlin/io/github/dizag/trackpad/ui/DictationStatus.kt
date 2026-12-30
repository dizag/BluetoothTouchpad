package io.github.dizag.trackpad.ui

import io.github.dizag.shared.Observed
import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.core.dictation.StatusSink

/** The last note about dictation, for the screens; null before the first one. */
class DictationStatus(private val last: ScreenValue<DictationNote?>) : StatusSink, Observed<DictationNote?> by last {
    override fun show(note: DictationNote) = last.set(note)
}
