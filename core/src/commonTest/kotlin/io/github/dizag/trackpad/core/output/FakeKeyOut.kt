package io.github.dizag.trackpad.core.output

/** With [atOnce] a batch is over before submit returns, otherwise when [finish] says. */
class FakeKeyOut : KeyOut {
    var atOnce = true
    val batches = mutableListOf<List<KeyStep>>()

    /** How many batches are not over yet. */
    val waiting: Int get() = pending.size
    private val pending = ArrayDeque<(Boolean, Int) -> Unit>()

    override fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit,
        onDone: (completed: Boolean) -> Unit,
    ) {
        batches += batch
        val end = { completed: Boolean, sent: Int ->
            onSent(sent)
            onDone(completed)
        }
        if (atOnce) end(true, batch.size) else pending += end
    }

    /** Ends the oldest batch, of which [sent] steps have reached the computer. */
    fun finish(completed: Boolean = true, sent: Int = if (completed) Int.MAX_VALUE else 0) =
        pending.removeFirst()(completed, sent)
}
