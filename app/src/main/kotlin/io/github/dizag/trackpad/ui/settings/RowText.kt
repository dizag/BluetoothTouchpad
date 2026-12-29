package io.github.dizag.trackpad.ui.settings

import android.content.Context
import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.widget.TextView
import io.github.dizag.trackpad.R

/** The name of a row, with its note on a quieter line under it. */
internal fun Context.rowText(name: Int, note: Int?): CharSequence {
    val text = SpannableStringBuilder(getString(name))
    if (note == null) return text
    val start = text.length
    text.append('\n').append(getString(note))
    listOf(ForegroundColorSpan(getColor(R.color.note_text)), RelativeSizeSpan(NOTE_SIZE)).forEach {
        text.setSpan(it, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    return text
}

/** The size of a row's text and the height a finger needs. */
internal fun TextView.sizeAsRow() {
    textSize = 16f
    minHeight = resources.getDimensionPixelSize(R.dimen.touch_target)
}

/** A row on the dark ground of the settings; a button keeps the color that says it is one. */
internal fun TextView.styleAsRow() {
    sizeAsRow()
    setTextColor(Color.WHITE)
}

private const val NOTE_SIZE = 0.875f
