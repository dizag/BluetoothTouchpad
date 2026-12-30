package io.github.dizag.magnifier

/** Keeps the posted blocks until the test runs them. */
class ManualQueue : TaskQueue {
    private val waiting = ArrayDeque<() -> Unit>()

    override fun post(block: () -> Unit) {
        waiting.add(block)
    }

    fun runAll() {
        while (waiting.isNotEmpty()) waiting.removeFirst()()
    }
}
