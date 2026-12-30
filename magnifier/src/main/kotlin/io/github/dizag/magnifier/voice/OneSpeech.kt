package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.TaskQueue
import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd

/**
 * One speech at a time, for every [io.github.dizag.magnifier.core.reading.Speaker]: a new one stops the one before it.
 * The end of a speech is told later on [main], as Speaker promises.
 */
internal class OneSpeech<S : Speech>(private val main: TaskQueue) {
    var current: S? = null
        private set

    /** [make] gets what the speech must call once, when it is over. */
    fun begin(onEnd: (SpeechEnd) -> Unit, make: (onOver: (SpeechEnd) -> Unit) -> S): S {
        stop()
        return make { over(it, onEnd) }.also { current = it }
    }

    fun stop() {
        current?.stop()
    }

    private fun over(end: SpeechEnd, onEnd: (SpeechEnd) -> Unit) {
        current = null
        main.post { onEnd(end) }
    }
}
