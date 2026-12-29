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
    fun listening() = tell(Buzz.LISTENING, "слушам")

    fun nothingHeard() = tell(Buzz.NOTHING_HEARD, "не чух нищо")

    fun noModel() = tell(Buzz.NOTHING_HEARD, "моделът за реч не е зареден")

    fun micUnavailable() = tell(Buzz.NOTHING_HEARD, "микрофонът не е достъпен")

    fun noLink() = tell(Buzz.NO_LINK, "няма връзка")

    /** A text that will not be typed, left in the field to be read. */
    fun notTyped(text: String) = tell(Buzz.NO_LINK, text)

    /** Typing stopped half way; the field keeps the text. */
    fun cutOff() = haptics.play(Buzz.NO_LINK)

    fun typing(text: String) = status.show(text)

    fun skipped(characters: String) = status.show("пропуснати: $characters")

    fun deleted() = status.show("изтрито")

    fun stillTyping() = status.show("още се въвежда")

    fun caretElsewhere() = status.show("мястото на курсора е сменено")

    private fun tell(buzz: Buzz, text: String) {
        haptics.play(buzz)
        status.show(text)
    }
}
