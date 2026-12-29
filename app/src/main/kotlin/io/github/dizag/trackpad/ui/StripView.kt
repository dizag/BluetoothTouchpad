package io.github.dizag.trackpad.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import io.github.dizag.trackpad.R

/** Everything the strip reports. */
interface StripListener : TalkActions, FieldActions

/**
 * The strip at the top: the talk button, the field and the buttons of the panels.
 * It gives events and shows a text and which panel button is lit.
 */
class StripView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    fun connect(listener: StripListener) {
        findViewById<TalkButton>(R.id.talk).connect(listener)
        findViewById<FieldView>(R.id.field).connect(listener)
    }

    fun connectPanels(onArrows: () -> Unit, onNumbers: () -> Unit) {
        findViewById<View>(R.id.arrows_button).setOnClickListener { onArrows() }
        findViewById<View>(R.id.numbers_button).setOnClickListener { onNumbers() }
    }

    fun lightPanels(arrows: Boolean, numbers: Boolean) {
        findViewById<View>(R.id.arrows_button).isActivated = arrows
        findViewById<View>(R.id.numbers_button).isActivated = numbers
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
