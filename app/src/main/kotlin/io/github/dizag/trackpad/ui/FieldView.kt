package io.github.dizag.trackpad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import io.github.dizag.trackpad.R

/** The field: shows a text and follows the first finger put on it. */
class FieldView(context: Context, attrs: AttributeSet?) : TextView(context, attrs) {
    private var gesture: FieldGesture? = null
    private var actions: FieldActions? = null

    /** The finger being followed. */
    private var finger = NONE

    fun connect(actions: FieldActions) {
        val slop = ViewConfiguration.get(context).scaledTouchSlop / resources.displayMetrics.density
        gesture = FieldGesture(ViewScheduler(this), slop, actions)
        this.actions = actions
    }

    // Taps and holds are told from the touches; a screen reader gets them as named actions.
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (text.isEmpty()) info.contentDescription = context.getString(R.string.field_description)
        info.isClickable = true
        info.addNamed(AccessibilityNodeInfo.ACTION_CLICK, R.string.press_enter_action)
        info.isLongClickable = true
        info.addNamed(AccessibilityNodeInfo.ACTION_LONG_CLICK, R.string.open_settings_action)
    }

    private fun AccessibilityNodeInfo.addNamed(action: Int, name: Int) =
        addAction(AccessibilityNodeInfo.AccessibilityAction(action, context.getString(name)))

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        when (action) {
            AccessibilityNodeInfo.ACTION_CLICK -> actions?.tapped()
            AccessibilityNodeInfo.ACTION_LONG_CLICK -> actions?.held()
            else -> return super.performAccessibilityAction(action, arguments)
        }
        return true
    }

    // The gesture tells a tap from a swipe and a hold.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                finger = event.getPointerId(0)
                at(event, 0) { x, y -> gesture?.down(x, y) }
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(finger)
                if (index >= 0) at(event, index) { x, y -> gesture?.move(x, y) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP ->
                if (event.getPointerId(event.actionIndex) == finger) {
                    at(event, event.actionIndex) { x, y -> gesture?.up(x, y) }
                    finger = NONE
                }
            MotionEvent.ACTION_CANCEL -> cancel()
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) cancel()
    }

    override fun onDetachedFromWindow() {
        cancel()
        super.onDetachedFromWindow()
    }

    private fun cancel() {
        finger = NONE
        gesture?.cancel()
    }

    private inline fun at(event: MotionEvent, index: Int, use: (x: Float, y: Float) -> Unit) {
        val density = resources.displayMetrics.density
        use(event.getX(index) / density, event.getY(index) / density)
    }

    private companion object {
        const val NONE = -1
    }
}
