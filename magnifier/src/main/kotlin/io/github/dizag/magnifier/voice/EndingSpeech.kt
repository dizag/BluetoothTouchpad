package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.reading.Speech
import io.github.dizag.magnifier.core.reading.SpeechEnd

/** A speech in lines that is over only once. [onOver] is called at once, even from inside a function of this class. */
internal abstract class EndingSpeech(private val onOver: (SpeechEnd) -> Unit) : Speech {
    protected var isOver = false
        private set
    private var isWhole = false

    /** Nothing of what was given is still to be heard. */
    protected abstract val isAllSaid: Boolean

    /** How the speech ends when everything is said. */
    protected open val lastEnd: SpeechEnd get() = SpeechEnd.FINISHED

    /** Says each of the [lines] apart, after all that was given before. None of them is blank. */
    protected abstract fun sayLines(lines: List<String>)

    /** A heading does not run into what follows it, nor an amount into the one in the next line. */
    final override fun say(text: String) = sayLines(text.lines().filter { it.isNotBlank() })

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
