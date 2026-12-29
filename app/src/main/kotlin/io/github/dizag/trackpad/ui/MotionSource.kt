package io.github.dizag.trackpad.ui

import android.view.MotionEvent

/** What is read of a MotionEvent; positions in px, pointers and samples by index. */
interface MotionSource {
    val action: Int
    val actionIndex: Int
    val timeMs: Long
    val pointerCount: Int
    val historySize: Int

    fun id(pointer: Int): Int

    fun x(pointer: Int): Float

    fun y(pointer: Int): Float

    fun historicalTimeMs(sample: Int): Long

    fun historicalX(pointer: Int, sample: Int): Float

    fun historicalY(pointer: Int, sample: Int): Float
}

class MotionEventSource(private val event: MotionEvent) : MotionSource {
    override val action get() = event.actionMasked
    override val actionIndex get() = event.actionIndex
    override val timeMs get() = event.eventTime
    override val pointerCount get() = event.pointerCount
    override val historySize get() = event.historySize

    override fun id(pointer: Int) = event.getPointerId(pointer)

    override fun x(pointer: Int) = event.getX(pointer)

    override fun y(pointer: Int) = event.getY(pointer)

    override fun historicalTimeMs(sample: Int) = event.getHistoricalEventTime(sample)

    override fun historicalX(pointer: Int, sample: Int) = event.getHistoricalX(pointer, sample)

    override fun historicalY(pointer: Int, sample: Int) = event.getHistoricalY(pointer, sample)
}
