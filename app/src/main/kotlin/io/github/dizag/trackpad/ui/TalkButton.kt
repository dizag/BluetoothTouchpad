package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.TextView

/**
 * Held down, not clicked: it stays down until its finger lifts, wherever the finger goes. When the
 * screen turns, the button goes away with it and the hold ends as if the finger were lifted, so
 * that what was said is used. A hold that the system ends for another reason is cancelled.
 */
class TalkButton(context: Context, attrs: AttributeSet?) : TextView(context, attrs) {
    private var hold: HoldFinger? = null
    private var beingReplaced: () -> Boolean = { false }

    /** How the screen was turned when a finger last landed. */
    private var rotation: Int? = null

    /** [beingReplaced] says whether the screen goes away only for the same one, laid out anew. */
    fun connect(onDown: () -> Unit, onUp: () -> Unit, onCancel: () -> Unit, beingReplaced: () -> Boolean) {
        hold = HoldFinger(onDown, onUp, onCancel)
        this.beingReplaced = beingReplaced
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val finger = event.getPointerId(event.actionIndex)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                rotation = display?.rotation
                change { down(finger) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> change { up(finger) }
            // A turn may take the touch away before the activity hears of it.
            MotionEvent.ACTION_CANCEL -> change { interrupt(beingReplaced() || display?.rotation != rotation) }
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) change { interrupt(beingReplaced()) }
    }

    override fun onDetachedFromWindow() {
        change { interrupt(beingReplaced()) }
        super.onDetachedFromWindow()
    }

    private inline fun change(how: HoldFinger.() -> Unit) {
        val hold = hold ?: return
        hold.how()
        isPressed = hold.isHeld
    }
}
