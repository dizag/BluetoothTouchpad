package io.github.dizag.trackpad.core.gesture

/** The speed of a point over its latest samples; a silence longer than the window is a stop. */
internal class RecentMovement(private val windowMs: () -> Long) {
    private class Sample(val timeMs: Long, val point: Point)

    private val samples = ArrayDeque<Sample>()

    fun add(timeMs: Long, point: Point) {
        samples.add(Sample(timeMs, point))
        while (samples.first().timeMs < timeMs - windowMs()) samples.removeFirst()
    }

    /** In dp/ms at [atMs]; zero with less than two moments in the window before it. */
    fun velocity(atMs: Long): Point {
        val first = samples.firstOrNull { it.timeMs >= atMs - windowMs() } ?: return Point.ZERO
        val last = samples.last()
        val ms = last.timeMs - first.timeMs
        if (ms <= 0) return Point.ZERO
        return Point((last.point.x - first.point.x) / ms, (last.point.y - first.point.y) / ms)
    }
}
