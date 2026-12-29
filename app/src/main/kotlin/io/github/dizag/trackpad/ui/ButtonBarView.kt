package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut

/**
 * The visible left and right button. Each is a view of its own, for its look and its
 * description, but all the fingers are read here.
 */
class ButtonBarView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private var fingers: BarFingers? = null

    fun connect(buttons: ButtonOut) {
        val views = mapOf(
            MouseButton.LEFT to findViewById<View>(R.id.button_left),
            MouseButton.RIGHT to findViewById<View>(R.id.button_right),
        )
        val connected = BarFingers(object : ButtonOut {
            override fun button(b: MouseButton, down: Boolean) {
                views[b]?.isPressed = down
                buttons.button(b, down)
            }
        })
        fingers = connected
        views.forEach { (button, view) -> view.setOnClickListener { connected.click(button) } }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    // A press is a button of the computer's mouse, not a click on this view.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val finger = event.getPointerId(index)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // With the first finger no other is down, whatever became of the previous touch.
                if (event.actionMasked == MotionEvent.ACTION_DOWN) fingers?.cancel()
                fingers?.down(finger, buttonAt(event.getX(index)))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> fingers?.up(finger)
            MotionEvent.ACTION_CANCEL -> fingers?.cancel()
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) fingers?.cancel()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (!isVisible) fingers?.cancel()
    }

    override fun onDetachedFromWindow() {
        fingers?.cancel()
        super.onDetachedFromWindow()
    }

    /** A finger that lands at a side edge is on a button, not going back. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        keepSideSwipes()
    }

    private fun buttonAt(x: Float): MouseButton =
        if (x < findViewById<View>(R.id.button_right).left) MouseButton.LEFT else MouseButton.RIGHT
}
