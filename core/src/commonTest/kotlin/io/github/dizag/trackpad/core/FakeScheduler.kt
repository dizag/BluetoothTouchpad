package io.github.dizag.trackpad.core

/** A clock that only moves when a test advances it. */
class FakeScheduler : Scheduler {
    private class Task(val timeMs: Long, val block: () -> Unit)

    private val tasks = mutableListOf<Task>()
    private var now = 0L

    override fun nowMs(): Long = now

    override fun at(timeMs: Long, block: () -> Unit): Cancellable {
        val task = Task(timeMs, block)
        tasks.add(task)
        return object : Cancellable {
            override fun cancel() {
                tasks.remove(task)
            }
        }
    }

    /** Runs everything that falls due within [ms], earliest first. */
    fun advanceBy(ms: Long) {
        val end = now + ms
        while (true) {
            val next = tasks.filter { it.timeMs <= end }.minByOrNull { it.timeMs } ?: break
            tasks.remove(next)
            now = maxOf(now, next.timeMs)
            next.block()
        }
        now = end
    }
}
