package io.github.dizag.magnifier.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.text.ReadingLanguage

/**
 * Shows a [Notice] and leaves at least half of the place to what it is about, unless the button needs more. With very
 * large letters the text scrolls; the button is always in sight.
 */
class NoticeView(context: Context, attributes: AttributeSet?) : LinearLayout(context, attributes) {
    private val text: TextView by lazy { findViewById(R.id.notice_text) }
    private val button: Button by lazy { findViewById(R.id.notice_offer) }

    /** The text is set when the view is already seen: only then does a screen reader say it. */
    fun show(notice: Notice?, onOffer: (Offer) -> Unit) {
        visibility = if (notice == null) GONE else VISIBLE
        val words = notice?.lines?.joinToString("\n", transform = ::wordsOf).orEmpty()
        if (text.text.toString() != words) text.text = words
        val offer = notice?.offer
        button.visibility = if (offer == null) View.GONE else View.VISIBLE
        if (offer != null) {
            button.setText(offer.label)
            button.setOnClickListener { onOffer(offer) }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val whole = MeasureSpec.getSize(heightMeasureSpec)
        val most = maxOf(whole / 2, heightForButton(widthMeasureSpec)).coerceAtMost(whole)
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST))
    }

    /** What the button takes when nothing is left for the text. */
    private fun heightForButton(widthMeasureSpec: Int): Int {
        if (button.visibility == View.GONE) return 0
        val anyHeight = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        measureChildWithMargins(button, widthMeasureSpec, 0, anyHeight, 0)
        val margins = children().sumOf { (it.layoutParams as MarginLayoutParams).run { topMargin + bottomMargin } }
        return paddingTop + paddingBottom + margins + button.measuredHeight
    }

    private fun children() = (0 until childCount).map(::getChildAt)

    private fun wordsOf(line: Line): String {
        val detail = line.language?.let { context.getString(nameOf(it)) } ?: line.characters ?: line.count
        return if (detail == null) context.getString(line.text) else context.getString(line.text, detail)
    }

    private fun nameOf(language: ReadingLanguage): Int = when (language) {
        ReadingLanguage.BULGARIAN -> R.string.magnifier_language_bulgarian
        ReadingLanguage.ENGLISH -> R.string.language_english
        ReadingLanguage.FRENCH -> R.string.language_french
    }
}
