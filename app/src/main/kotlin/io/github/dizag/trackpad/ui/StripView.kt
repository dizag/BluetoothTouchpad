package io.github.dizag.trackpad.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import io.github.dizag.trackpad.R

/** Everything the strip reports. */
interface StripListener : TalkActions, FieldActions

/** The strip at the top: the talk button and the field. It gives events and shows a text. */
class StripView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    fun connect(listener: StripListener) {
        findViewById<TalkButton>(R.id.talk).connect(listener)
        findViewById<FieldView>(R.id.field).connect(listener)
    }

    fun show(text: String) {
        findViewById<FieldView>(R.id.field).text = text
    }

    /** A swipe along the field that starts at the edge must not go back. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        keepSideSwipes()
    }
}
