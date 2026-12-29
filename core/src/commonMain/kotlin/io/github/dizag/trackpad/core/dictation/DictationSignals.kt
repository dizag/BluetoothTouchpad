package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics

/**
 * What the owner feels and reads about a dictation. The hand covers the phone, so what they must
 * not miss vibrates too.
 */
internal class DictationSignals(
    private val haptics: Haptics,
    private val status: StatusSink,
) {
    fun listening() = tell(Buzz.LISTENING, DictationNote.Listening)

    fun nothingHeard() = tell(Buzz.NOTHING_HEARD, DictationNote.NothingHeard)

    fun interrupted() = tell(Buzz.NOTHING_HEARD, DictationNote.Interrupted)

    fun noModel() = tell(Buzz.NOTHING_HEARD, DictationNote.NoModel)

    fun micUnavailable() = tell(Buzz.NOTHING_HEARD, DictationNote.MicUnavailable)

    fun noLink() = tell(Buzz.NO_LINK, DictationNote.NoLink)

    /** A text that will not be typed, left in the field to be read. */
    fun notTyped(text: String) = tell(Buzz.NO_LINK, DictationNote.Text(text))

    /** Typing stopped half way; the field keeps the text. */
    fun cutOff() = haptics.play(Buzz.NO_LINK)

    fun typing(text: String) = status.show(DictationNote.Text(text))

    fun entered() = status.show(DictationNote.Entered)

    fun skipped(characters: String) = status.show(DictationNote.Skipped(characters))

    fun deleted() = status.show(DictationNote.Deleted)

    fun stillTyping() = status.show(DictationNote.StillTyping)

    fun caretElsewhere() = status.show(DictationNote.CaretElsewhere)

    private fun tell(buzz: Buzz, note: DictationNote) {
        haptics.play(buzz)
        status.show(note)
    }
}
