package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.dictation.StatusSink
import java.util.concurrent.Executor

/**
 * The last text about dictation, for the screens. Shown from any thread; observers are added,
 * removed and called on the thread of [screens].
 */
class DictationStatus(private val screens: Executor) : StatusSink {
    @Volatile
    private var text = ""

    private val observers = mutableSetOf<(String) -> Unit>()

    fun observe(observer: (String) -> Unit) {
        observers += observer
        observer(text)
    }

    fun stopObserving(observer: (String) -> Unit) {
        observers -= observer
    }

    override fun show(text: String) {
        this.text = text
        screens.execute { observers.forEach { it(this.text) } }
    }
}
