package io.github.dizag.trackpad.ui

/** Says when the whole application is no longer on the screen. For the main thread only. */
interface AppHidden {
    fun observe(listener: () -> Unit)

    fun stopObserving(listener: () -> Unit)
}

/** Tells its listeners when [hidden] is called. */
class HiddenSignal : AppHidden {
    private val listeners = mutableListOf<() -> Unit>()

    override fun observe(listener: () -> Unit) {
        listeners.add(listener)
    }

    override fun stopObserving(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun hidden() = listeners.toList().forEach { it() }
}
