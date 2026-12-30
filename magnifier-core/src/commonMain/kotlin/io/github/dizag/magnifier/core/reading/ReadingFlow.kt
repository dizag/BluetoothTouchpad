package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.PageCleaner
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** What the person can do about a page. */
interface ReadingActions {
    /** Takes a photo and reads it. Ignored while a page is being recognised. */
    fun capture()

    /** Says the page from its beginning. */
    fun readAgain()

    /** Silence; the page stays on the screen. */
    fun stop()

    /** Reads the page in [language], from its beginning; null is the language the page is in. */
    fun choose(language: ReadingLanguage?)

    /** Forgets the page and aims again. */
    fun newPhoto()

    /** The person may have installed a voice. */
    fun voicesChanged()

    /** The screen is no longer seen. */
    fun leave()
}

/**
 * From a photo to a voice: the page is read aloud while it is being recognised. All calls, and all answers of [reader]
 * and [speaker], come on one thread. [show] gets each new state; nothing is shown before the first call.
 */
class ReadingFlow(
    private val reader: PageReader,
    private val cleaner: PageCleaner,
    speaker: Speaker,
    private val show: (ReadingState) -> Unit,
) : ReadingActions {
    private val voice = PageVoice(speaker) { publish() }
    private var page = PageSoFar(cleaner)
    private var chosen: ReadingLanguage? = null

    /** Where the page is, leaving the voice aside. */
    private var progress = Stage.AIMING

    /** The number of the latest photo; results of an earlier one are dropped. */
    private var photo = 0

    private val isRecognising: Boolean get() = progress == Stage.RECOGNISING
    private val language: ReadingLanguage get() = chosen ?: page.language

    override fun capture() {
        if (isRecognising) return
        startPage(Stage.RECOGNISING)
        val mine = ++photo
        reader.read { result -> if (mine == photo && isRecognising) receive(result) }
    }

    override fun readAgain() = readFromTheStart()

    override fun stop() {
        voice.silence()
        publish()
    }

    override fun choose(language: ReadingLanguage?) {
        chosen = language
        readFromTheStart()
    }

    override fun newPhoto() {
        if (isRecognising) reader.cancel()
        startPage(Stage.AIMING)
    }

    override fun voicesChanged() {
        if (voice.note == VoiceNote.MISSING) readFromTheStart()
    }

    /** A page already on the screen is recognised to its end, so that it is whole when the person comes back. */
    override fun leave() = if (isRecognising && page.text.isEmpty()) newPhoto() else stop()

    /** A choice is for one page. As long as no text came to be read in it, it waits for the next photo. */
    private fun startPage(stage: Stage) {
        if (page.text.isNotEmpty()) chosen = null
        page = PageSoFar(cleaner)
        voice.restart()
        progress = stage
        publish()
    }

    private fun receive(result: PageResult) {
        when (result) {
            is PageResult.Part -> {
                page.add(result.lines)
                if (result.last) progress = if (page.text.isEmpty()) Stage.NOTHING_FOUND else Stage.READY
            }
            PageResult.NoModel -> progress = Stage.NO_MODEL
            PageResult.NoPhoto -> progress = Stage.NO_PHOTO
            PageResult.Failed -> progress = Stage.FAILED
        }
        readOn()
    }

    private fun readFromTheStart() {
        voice.restart()
        readOn()
    }

    /** What is complete before the language is known waits for it, or for the end of the page. */
    private fun readOn() {
        if (chosen != null || page.isLanguageDecided || !isRecognising) {
            voice.follow(page.content, language, last = !isRecognising)
        }
        publish()
    }

    private fun publish() {
        val stage = if (voice.isSpeaking) Stage.SPEAKING else progress
        show(ReadingState(stage, page.text, language, chosen, voice.note, page.content.linesLeftOut, isRecognising))
    }
}
