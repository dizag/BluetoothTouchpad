package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ports.Observed

/** All that one screen follows: started and stopped together. */
class Watching {
    private val watches = mutableListOf<Watch<*>>()

    fun <T> add(source: Observed<T>, onChange: (T) -> Unit) {
        watches += Watch(source, onChange)
    }

    /** In the order they were added. */
    fun start() = watches.forEach { it.start() }

    fun stop() = watches.forEach { it.stop() }

    private class Watch<T>(private val source: Observed<T>, private val onChange: (T) -> Unit) {
        fun start() = source.observe(onChange)

        fun stop() = source.stopObserving(onChange)
    }
}
