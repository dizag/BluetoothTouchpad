package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd

/** A speech that is over only once. [onOver] is called at once, even from inside a function of this class. */
internal abstract class EndingSpeech(private val onOver: (SpeechEnd) -> Unit) : Speech {
    protected var isOver = false
        private set
    private var isWhole = false

    /** Nothing of what was given is still to be heard. */
    protected abstract val isAllSaid: Boolean

    /** How the speech ends when everything is said. */
    protected open val lastEnd: SpeechEnd get() = SpeechEnd.FINISHED

    fun finish(end: SpeechEnd) {
        if (isOver) return
        isOver = true
        onOver(end)
    }

    override fun end() {
        isWhole = true
        finishIfAllIsSaid()
    }

    override fun stop() = finish(SpeechEnd.STOPPED)

    protected fun finishIfAllIsSaid() {
        if (isWhole && isAllSaid) finish(lastEnd)
    }
}
