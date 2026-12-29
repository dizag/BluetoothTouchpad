package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** The surface of the trackpad: hands every touch on, without waiting for the next frame. */
class TrackpadView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var input: TouchInput? = null
    private var converter: TouchConverter? = null

    fun connect(input: TouchInput) {
        this.input = input
        converter = TouchConverter(resources.displayMetrics.density, input)
    }

    // A tap here is a click on the computer, not on this view.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) requestUnbufferedDispatch(event)
        converter?.accept(MotionEventSource(event))
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        // A hidden trackpad has no touch to cancel, and a cancel would let go of latched modifiers.
        if (!hasWindowFocus && isShown) input?.onCancel()
    }

    /** A swipe from the side edges moves the cursor instead of going back. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        keepSideSwipes()
    }
}
