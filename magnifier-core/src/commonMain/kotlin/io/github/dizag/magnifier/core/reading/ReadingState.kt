package io.github.dizag.magnifier.core.reading

import io.github.dizag.magnifier.core.text.ReadingLanguage

/** All that the screen shows about a page. */
data class ReadingState(
    val stage: Stage,
    /** What is recognised so far. */
    val text: String,
    /** The language of the voice; English until the page says otherwise. */
    val language: ReadingLanguage,
    /** The language the person chose, or null for the one the page is in. */
    val chosen: ReadingLanguage?,
    /** Why there is no sound, or null. */
    val voice: VoiceNote?,
    /** How many lines of [text] could not be read. Their place is marked in it. */
    val linesLeftOut: Int = 0,
    /** Whether more of the page may come, also while the voice speaks. */
    val isRecognising: Boolean = false,
)

/** While the voice speaks it is [SPEAKING], even if more of the page is still to come or has failed. */
enum class Stage { AIMING, RECOGNISING, SPEAKING, READY, NOTHING_FOUND, NO_MODEL, NO_PHOTO, FAILED }

/** What keeps the voice silent. */
enum class VoiceNote {
    /** The phone has no offline voice for the language. */
    MISSING,

    /** The phone has no speech engine. */
    NO_ENGINE,
    FAILED,
}
