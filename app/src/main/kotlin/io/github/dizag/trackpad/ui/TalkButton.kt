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

/** Held down, not clicked: it stays down until the finger lifts, wherever the finger goes. */
class TalkButton(context: Context, attrs: AttributeSet?) : TextView(context, attrs) {
    private var actions: TalkActions? = null
    private var held = false

    fun connect(actions: TalkActions) {
        this.actions = actions
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> hold()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> letGo()
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) letGo()
    }

    override fun onDetachedFromWindow() {
        letGo()
        super.onDetachedFromWindow()
    }

    private fun hold() {
        if (held) return
        held = true
        isPressed = true
        actions?.talkDown()
    }

    private fun letGo() {
        if (!held) return
        held = false
        isPressed = false
        actions?.talkUp()
    }
}
