package io.github.dizag.trackpad.core.typing

/** Ends a turn; [report] tells whoever asked for it. Called exactly once per turn. */
internal typealias TurnOver = (completed: Boolean, report: () -> Unit) -> Unit

/** Work that waits for its turn. Exactly one of [start] and [drop] is called. */
internal class Turn(val start: (TurnOver) -> Unit, val drop: () -> Unit)

/** Runs turns one after another. An interrupted turn takes the waiting ones with it. */
internal class Turns {
    private val waiting = ArrayDeque<Turn>()
    private var running = false

    /** While set, new turns only queue up: the loop or the caller above starts them. */
    private var held = false

    val isIdle: Boolean get() = !running && waiting.isEmpty()

    fun add(turn: Turn) {
        waiting.add(turn)
        startNext()
    }

    private fun startNext() {
        if (held) return
        held = true
        while (!running) {
            val turn = waiting.removeFirstOrNull() ?: break
            running = true
            turn.start(::over)
        }
        held = false
    }

    private fun over(completed: Boolean, report: () -> Unit) {
        running = false
        // Taken before the report, so that what it asks for is not dropped with the rest.
        val dropped = if (completed) emptyList() else waiting.toList().also { waiting.clear() }
        val wasHeld = held
        held = true
        report()
        dropped.forEach { it.drop() }
        held = wasHeld
        startNext()
    }
}
