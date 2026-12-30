package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * What the screen says to the person, and at most one thing that it offers to do. [pinned] is said too, and stays in
 * sight when the [lines] have to be scrolled.
 */
data class Notice(val lines: List<Line>, val offer: Offer? = null, val pinned: Line? = null)

/** A text from the resources, with the name of [language], the [characters] or the [count] in it if there are any. */
data class Line(
    val text: Int,
    val language: ReadingLanguage? = null,
    val characters: String? = null,
    val count: Int? = null,
)

/** What the button of a notice does; [label] is its text. */
enum class Offer(val label: Int) {
    GET_VOICE(R.string.get_voice),
    ALLOW_CAMERA(R.string.allow_camera),
    OPEN_SETTINGS(R.string.open_settings),
    TRY_AGAIN(R.string.try_again),
}

internal fun noticeOf(text: Int, offer: Offer? = null) = Notice(listOf(Line(text)), offer)
