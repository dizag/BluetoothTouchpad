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
 * Shows a [Notice] and leaves at least half of the place to what it is about. With very large letters the text scrolls;
 * the button is always in sight.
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
        val half = MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightMeasureSpec) / 2, MeasureSpec.AT_MOST)
        super.onMeasure(widthMeasureSpec, half)
    }

    private fun wordsOf(line: Line): String =
        line.language?.let { context.getString(line.text, context.getString(nameOf(it))) } ?: context.getString(line.text)

    private fun nameOf(language: ReadingLanguage): Int = when (language) {
        ReadingLanguage.BULGARIAN -> R.string.magnifier_language_bulgarian
        ReadingLanguage.ENGLISH -> R.string.language_english
        ReadingLanguage.FRENCH -> R.string.language_french
    }
}
