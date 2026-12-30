package io.github.dizag.trackpad.ui

import android.view.MotionEvent
import io.github.dizag.trackpad.core.gesture.Finger
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.ports.TouchInput

/** Turns motion events into touch frames in dp, one for every sample the system has. */
class TouchConverter(private val pxPerDp: Float, private val input: TouchInput) {
    fun accept(event: MotionSource) {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Before this no finger was down, whatever became of the previous touch.
                input.onFrame(TouchFrame(event.timeMs, emptyList()))
                current(event)
            }
            MotionEvent.ACTION_MOVE -> {
                for (sample in 0 until event.historySize) historical(event, sample)
                current(event)
            }
            MotionEvent.ACTION_POINTER_DOWN -> current(event)
            MotionEvent.ACTION_POINTER_UP -> {
                current(event)
                current(event, lifted = event.actionIndex)
            }
            MotionEvent.ACTION_UP -> {
                current(event)
                input.onFrame(TouchFrame(event.timeMs, emptyList()))
            }
            MotionEvent.ACTION_CANCEL -> input.onCancel()
        }
    }

    private fun current(event: MotionSource, lifted: Int = NONE) {
        val fingers = ArrayList<Finger>(event.pointerCount)
        for (i in 0 until event.pointerCount) {
            if (i != lifted) fingers.add(finger(event.id(i), event.x(i), event.y(i)))
        }
        input.onFrame(TouchFrame(event.timeMs, fingers))
    }

    private fun historical(event: MotionSource, sample: Int) {
        val fingers = ArrayList<Finger>(event.pointerCount)
        for (i in 0 until event.pointerCount) {
            fingers.add(finger(event.id(i), event.historicalX(i, sample), event.historicalY(i, sample)))
        }
        input.onFrame(TouchFrame(event.historicalTimeMs(sample), fingers))
    }

    private fun finger(id: Int, x: Float, y: Float) = Finger(id, x / pxPerDp, y / pxPerDp)

    private companion object {
        const val NONE = -1
    }
}
