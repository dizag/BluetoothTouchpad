package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import io.github.dizag.trackpad.ports.TouchInput

/** The surface of the trackpad: hands every touch on, without waiting for the next frame. */
class TrackpadView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var input: TouchInput? = null
    private var converter: TouchConverter? = null

    /** Fingers are on this surface. */
    private var touched = false

    fun connect(input: TouchInput) {
        this.input = input
        converter = TouchConverter(resources.displayMetrics.density, input)
    }

    // A tap here is a click on the computer, not on this view.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) requestUnbufferedDispatch(event)
        touched = event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL
        converter?.accept(MotionEventSource(event))
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        // Only the surface that is shown has a touch to cancel.
        if (!hasWindowFocus && isShown) input?.onCancel()
    }

    /** Turning the phone takes the surface away from under the fingers. */
    override fun onDetachedFromWindow() {
        if (touched) input?.onCancel()
        touched = false
        super.onDetachedFromWindow()
    }

    /** A swipe from the side edges moves the cursor instead of going back. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        keepSideSwipes()
    }
}
