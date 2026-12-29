package io.github.dizag.trackpad.core.dictation

/** What there is to say about a dictation. The screen puts it in words. */
sealed interface DictationNote {
    /** The dictated text itself. */
    data class Text(val text: String) : DictationNote

    /** The computer has no key for these. */
    data class Skipped(val characters: String) : DictationNote

    data object Listening : DictationNote

    data object NothingHeard : DictationNote

    /** The hold ended before the owner let go, so nothing of it is typed. */
    data object Interrupted : DictationNote

    data object NoModel : DictationNote

    data object MicUnavailable : DictationNote

    /** The owner did not allow the microphone. */
    data object MicRefused : DictationNote

    data object NoLink : DictationNote

    data object Deleted : DictationNote

    data object StillTyping : DictationNote

    /** The last dictation is no longer certain to be before the caret. */
    data object CaretElsewhere : DictationNote

    /** Enter was pressed. */
    data object Entered : DictationNote
}
