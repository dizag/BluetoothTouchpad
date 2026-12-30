package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.ports.Observed

/** The answer of [isAllowed], asked again at each of [signals]. They are watched only while somebody follows it. */
class MotionAllowed(private val signals: List<Signal>, private val isAllowed: () -> Boolean) : Observed<Boolean> {
    private val observers = mutableSetOf<(Boolean) -> Unit>()
    private var watches = emptyList<Cancellable>()
    private var answer = false

    override fun observe(observer: (Boolean) -> Unit) {
        // Before the question, so that no change falls between the two.
        if (observers.isEmpty()) watches = signals.map { it.watch(::ask) }
        ask()
        observers += observer
        observer(answer)
    }

    override fun stopObserving(observer: (Boolean) -> Unit) {
        if (observers.remove(observer) && observers.isEmpty()) watches.forEach { it.cancel() }
    }

    /** Only a changed answer is told: a repeated one would restart what follows it. */
    private fun ask() {
        val now = isAllowed()
        if (now == answer) return
        answer = now
        observers.forEach { it(now) }
    }
}
