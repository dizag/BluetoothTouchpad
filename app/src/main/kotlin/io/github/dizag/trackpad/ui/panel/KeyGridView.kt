package io.github.dizag.trackpad.ui.panel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Checkable
import android.widget.CheckedTextView
import android.widget.TextView
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.ui.keepSideSwipes
import kotlin.math.roundToInt

/**
 * Draws rows of keys and says which are down. Each key is a view of its own, for its look and
 * its description, but all the fingers are read here.
 */
class KeyGridView(context: Context, attrs: AttributeSet?) : ViewGroup(context, attrs), KeyGrid {
    private var rows = emptyList<KeyRow>()
    private var rects = emptyList<KeyRect>()

    /** Where a finger counts for a key: the gaps are only for the look, so no press is lost in them. */
    private var cells = emptyList<KeyRect>()
    private val keys = mutableMapOf<Int, TextView>()
    private var fingers: KeyFingers? = null
    private val gap = GAP_DP * resources.displayMetrics.density

    override fun show(rows: List<KeyRow>, listener: KeyListener) {
        fingers?.cancel()
        this.rows = rows
        removeAllViews()
        keys.clear()
        rows.forEach { row -> row.keys.forEach { keys[it.id] = add(it) } }
        fingers = KeyFingers(object : KeyListener {
            override fun keyDown(id: Int) {
                keys[id]?.isPressed = true
                listener.keyDown(id)
            }

            override fun keyUp(id: Int) {
                keys[id]?.isPressed = false
                listener.keyUp(id)
            }

            override fun keyCancelled(id: Int) {
                keys[id]?.isPressed = false
                listener.keyCancelled(id)
            }
        })
    }

    override fun setLit(id: Int, lit: Boolean) {
        keys[id]?.let {
            it.isActivated = lit
            // What a screen reader says of a toggle.
            (it as? Checkable)?.isChecked = lit
        }
    }

    override fun setLabel(id: Int, label: String, description: String?) {
        keys[id]?.let {
            it.text = label
            it.contentDescription = description
        }
    }

    private fun add(spec: KeySpec) = keyView(spec.toggle).also {
        it.text = spec.label
        it.contentDescription = spec.description
        it.gravity = Gravity.CENTER
        it.setTextColor(Color.WHITE)
        it.setTextSize(TypedValue.COMPLEX_UNIT_SP, spec.textSp)
        it.setBackgroundResource(if (spec.toggle) R.drawable.toggle_key_background else R.drawable.key_background)
        // Touches never get this far: a click comes from a screen reader.
        it.setOnClickListener { fingers?.click(spec.id) }
        addView(it)
    }

    /** A toggle takes the style of plain text too: its own would write at the side of the key. */
    private fun keyView(toggle: Boolean): TextView =
        if (toggle) CheckedTextView(context, null, android.R.attr.textViewStyle) else TextView(context)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        rects = keyRects(rows, width.toFloat(), height.toFloat(), gap)
        cells = keyRects(rows, width.toFloat(), height.toFloat(), gap = 0f)
        rects.forEach {
            keys[it.id]?.measure(
                MeasureSpec.makeMeasureSpec((it.right - it.left).roundToInt(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((it.bottom - it.top).roundToInt(), MeasureSpec.EXACTLY),
            )
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        rects.forEach {
            keys[it.id]?.layout(
                it.left.roundToInt(),
                it.top.roundToInt(),
                it.right.roundToInt(),
                it.bottom.roundToInt(),
            )
        }
        // A finger that lands at a side edge is on a key, not going back.
        keepSideSwipes()
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    // A press is a key on the computer, not a click on this view.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val finger = event.getPointerId(index)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                // With the first finger no other is down, whatever became of the previous touch.
                if (event.actionMasked == MotionEvent.ACTION_DOWN) fingers?.cancel()
                fingers?.down(finger, cells.keyAt(event.getX(index), event.getY(index)))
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

    private companion object {
        const val GAP_DP = 4f
    }
}
