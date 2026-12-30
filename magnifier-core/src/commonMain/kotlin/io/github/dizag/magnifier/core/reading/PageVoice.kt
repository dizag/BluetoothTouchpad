package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.PageText
import io.github.dizag.magnifier.core.text.ReadingLanguage
import io.github.dizag.magnifier.core.text.SpokenPart
import io.github.dizag.magnifier.core.text.withoutLeftOut

/**
 * Says a growing text aloud, each sentence once, until it is silenced. [onOver] is told when a speech is over, but not
 * after [silence]: a missing voice noticed only after leaving is not reported until the page is read again.
 */
internal class PageVoice(private val speaker: Speaker, private val onOver: () -> Unit) {
    private var sentences = SpokenPart()
    private var speech: Speech? = null

    /** The number of the latest speech; news of an earlier one is dropped. */
    private var number = 0
    private var silenced = false

    /** Why the last speech could not be heard. It stays until the next start. */
    var note: VoiceNote? = null
        private set

    val isSpeaking: Boolean get() = speech != null

    /** The next text is said from its beginning. */
    fun restart() {
        silence()
        sentences = SpokenPart()
        silenced = false
        note = null
    }

    /**
     * Says what is newly complete in [page]. With [last] that is all the rest, and whether lines are left out; the
     * speech can then finish.
     */
    fun follow(page: PageText, language: ReadingLanguage, last: Boolean) {
        if (silenced) return
        say(sentences.next(page.text, last).withoutLeftOut(), language)
        if (!last) return
        if (page.linesLeftOut > 0) say(leftOutNotice(language), language)
        speech?.end()
    }

    /** Nothing more is said before the next [restart]. */
    fun silence() {
        silenced = true
        speech?.stop()
        speech = null
    }

    private fun say(text: String, language: ReadingLanguage) {
        if (text.isNotEmpty()) (speech ?: begin(language)).say(text)
    }

    private fun begin(language: ReadingLanguage): Speech {
        val mine = ++number
        return speaker.begin(language) { end -> if (mine == number && isSpeaking) over(end) }.also { speech = it }
    }

    /** A speech that ended before its text did is not begun again in the middle. */
    private fun over(end: SpeechEnd) {
        speech = null
        silenced = true
        note = when (end) {
            SpeechEnd.FINISHED, SpeechEnd.STOPPED -> null
            SpeechEnd.NO_VOICE -> VoiceNote.MISSING
            SpeechEnd.NO_ENGINE -> VoiceNote.NO_ENGINE
            SpeechEnd.FAILED -> VoiceNote.FAILED
        }
        onOver()
    }
}
