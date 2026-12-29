package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.TextView

/** What holding the talk button says. */
interface TalkActions {
    fun talkDown()

    fun talkUp()
}

/** Held down, not clicked: it stays down until its finger lifts, wherever the finger goes. */
class TalkButton(context: Context, attrs: AttributeSet?) : TextView(context, attrs) {
    private var hold: HoldFinger? = null

    fun connect(actions: TalkActions) {
        hold = HoldFinger(actions)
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
