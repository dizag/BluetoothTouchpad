package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** Takes a photo of the page and recognises it. */
interface PageReader {
    /**
     * [onResult] is called later, on the thread of the caller, for each part. Every read ends with exactly one last
     * part or one failure, which may come after parts, unless it is cancelled. A new read may directly follow [cancel].
     */
    fun read(onResult: (PageResult) -> Unit)

    /** Gives up the page being read. A result already on its way may still come. */
    fun cancel()
}

/** What became of a page, or of a part of it. */
sealed interface PageResult {
    /** The new [lines] only, in reading order. A page without lines is one empty part. */
    data class Part(val lines: List<PageLine>, val last: Boolean) : PageResult

    /** There is no model to recognise with. */
    data object NoModel : PageResult

    /** The camera gave no photo. */
    data object NoPhoto : PageResult

    data object Failed : PageResult
}

/** Text to speech. */
interface Speaker {
    /**
     * Opens a speech in [language]. [onEnd] is called exactly once, on the thread of the caller, and never from
     * inside this function or a function of the [Speech].
     */
    fun begin(language: ReadingLanguage, onEnd: (SpeechEnd) -> Unit): Speech
}

/** One speech, said piece by piece. */
interface Speech {
    /** Says [text] after all that was given before. */
    fun say(text: String)

    /** Nothing more will be given; the speech finishes when all of it is said. */
    fun end()

    /** Silence at once. */
    fun stop()
}

/** Why a speech is over. */
enum class SpeechEnd { FINISHED, STOPPED, NO_VOICE, NO_ENGINE, FAILED }
