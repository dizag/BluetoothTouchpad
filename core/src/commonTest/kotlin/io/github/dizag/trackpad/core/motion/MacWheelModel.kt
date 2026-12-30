package io.github.dizag.trackpad.core.motion

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * How far macOS scrolls for a wheel event: its scroll acceleration (IOHIDFamily,
 * `IOHIDScrollAccelerator`) at the default scrolling speed. A wheel that declares a finer
 * [resolution] than the usual 9 stretches the curve, so each of its units scrolls less.
 */
class MacWheelModel(resolution: Int) {
    private class Segment(val upTo: Double, val slope: Double, val offset: Double)

    private class Event(val gapMs: Double, val units: Int)

    private val finer = resolution / 9.0
    private val curve = listOf(
        Segment(0.059, 9.55, 0.0),
        Segment(0.134, 21.72, 0.0),
        Segment(0.579, 21.24, 0.0),
        Segment(1.612, 41.35, 0.0),
        Segment(3.079, 20.76, 20.89),
        Segment(3.927, 12.35, 46.78),
        Segment(4.629, 8.29, 62.74),
        Segment(Double.MAX_VALUE, 7.33, 67.16),
    ).map { Segment(it.upTo * finer, it.slope / finer, it.offset) }
    private val recent = ArrayDeque<Event>()
    private var lastMs: Long? = null

    /** Points on the page for [units] of the wheel in one direction, arriving at [atMs]. */
    fun points(units: Int, atMs: Long): Double {
        val gap = lastMs?.let { (atMs - it).toDouble() } ?: Double.MAX_VALUE
        lastMs = atMs
        if (gap > FORGET_MS) recent.clear()
        recent.addFirst(Event(gap, units))
        if (recent.size > REMEMBERED) recent.removeLast()

        val speed = speed()
        return curve.first { speed <= it.upTo }.let { it.slope * speed + it.offset }
    }

    private fun speed(): Double {
        var time = 0.0
        var units = 0
        var count = 0
        for (event in recent) {
            units += event.units
            count++
            time += min(event.gapMs, LONGEST_GAP_MS)
            if (event.gapMs > LONGEST_GAP_MS || time >= FORGET_MS) break
        }
        val gap = min(LONGEST_GAP_MS, max(1.0, time / count))
        val each = (2 * gap * gap - 955 * gap + 98369) / 65536 * units / count
        return if (count > 2) each * sqrt(count.toDouble()) else each
    }

    private companion object {
        const val REMEMBERED = 9
        const val LONGEST_GAP_MS = 150.0
        const val FORGET_MS = 500.0
    }
}
