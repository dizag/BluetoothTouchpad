package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.TextView

/**
 * Held down, not clicked: it stays down until its finger lifts, wherever the finger goes. A hold
 * that the system ends, as when the screen turns, is cancelled.
 */
class TalkButton(context: Context, attrs: AttributeSet?) : TextView(context, attrs) {
    private var hold: HoldFinger? = null

    fun connect(onDown: () -> Unit, onUp: () -> Unit, onCancel: () -> Unit) {
        hold = HoldFinger(onDown, onUp, onCancel)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val finger = event.getPointerId(event.actionIndex)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> change { down(finger) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> change { up(finger) }
            MotionEvent.ACTION_CANCEL -> change { cancel() }
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) change { cancel() }
    }

    override fun onDetachedFromWindow() {
        change { cancel() }
        super.onDetachedFromWindow()
    }

    private inline fun change(how: HoldFinger.() -> Unit) {
        val hold = hold ?: return
        hold.how()
        isPressed = hold.isHeld
    }
}
