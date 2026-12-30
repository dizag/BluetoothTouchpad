package io.github.dizag.magnifier.ui

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View

/** Fingers on the photo of the page: they move it, two enlarge it, and two taps enlarge it or show it whole. */
class PhotoTouch(context: Context, private val change: (Enlargement.() -> Unit) -> Unit) : View.OnTouchListener {
    private var spread = 1f
    private val pinch = pinch(context) { spread = it }

    private val taps = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(event: MotionEvent): Boolean {
                change { tapTwiceAt(event.x, event.y) }
                return true
            }
        },
    ).apply { setIsLongpressEnabled(false) }

    fun listenOn(photo: View) = photo.setOnTouchListener(this)

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        follow(event)
        if (taps.onTouchEvent(event)) view.performClick()
        return true
    }

    /** The middle of the fingers jumps when one comes or goes; only a move of theirs moves the photo. */
    private fun follow(event: MotionEvent) {
        val fromX = pinch.focusX
        val fromY = pinch.focusY
        spread = 1f
        pinch.onTouchEvent(event)
        if (event.actionMasked != MotionEvent.ACTION_MOVE) return
        change {
            moveBy(pinch.focusX - fromX, pinch.focusY - fromY)
            enlargeBy(spread, pinch.focusX, pinch.focusY)
        }
    }
}
