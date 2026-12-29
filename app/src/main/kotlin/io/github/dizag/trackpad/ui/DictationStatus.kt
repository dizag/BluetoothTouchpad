package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.DictationNote
import io.github.dizag.trackpad.core.dictation.StatusSink
import java.util.concurrent.Executor

/**
 * The last note about dictation, for the screens; null before the first one. Shown from any
 * thread; observers are added, removed and called on the thread of [screens].
 */
class DictationStatus(screens: Executor) : StatusSink {
    private val last = ScreenValue<DictationNote?>(screens, null)

    fun observe(observer: (DictationNote?) -> Unit) = last.observe(observer)

    fun stopObserving(observer: (DictationNote?) -> Unit) = last.stopObserving(observer)

    override fun show(note: DictationNote) = last.set(note)
}
