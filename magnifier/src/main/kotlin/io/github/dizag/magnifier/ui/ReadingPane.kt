package io.github.dizag.magnifier.ui

import android.widget.ScrollView
import android.widget.TextView

/** The text of the page. The place where the person reads stays when more text comes below it. */
class ReadingPane(private val scroll: ScrollView, private val text: TextView) {
    /** The first letter that is seen; it means the same after the phone is turned and the lines are broken anew. */
    val place: Int
        get() {
            val lines = text.layout ?: return 0
            return lines.getLineStart(lines.getLineForVertical(scroll.scrollY - text.totalPaddingTop))
        }

    fun show(page: String) {
        if (text.text.toString() == page) return
        text.text = page
        if (page.isEmpty()) scroll.scrollTo(0, 0)
    }

    /** When the text is laid out. */
    fun returnTo(place: Int) {
        if (place == 0) return
        scroll.post {
            val lines = text.layout ?: return@post
            val line = lines.getLineForOffset(place.coerceAtMost(text.length()))
            scroll.scrollTo(0, text.totalPaddingTop + lines.getLineTop(line))
        }
    }
}
