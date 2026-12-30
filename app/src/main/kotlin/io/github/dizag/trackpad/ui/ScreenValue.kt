package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ports.Observed
import java.util.concurrent.Executor

/**
 * The last of a value, for the screens. Set from any thread; observers are added, removed and
 * called on the thread of [screens].
 */
class ScreenValue<T>(private val screens: Executor, initial: T) : Observed<T> {
    @Volatile
    var value = initial
        private set

    private val observers = mutableSetOf<(T) -> Unit>()

    override fun observe(observer: (T) -> Unit) {
        observers += observer
        observer(value)
    }

    override fun stopObserving(observer: (T) -> Unit) {
        observers -= observer
    }

    fun set(value: T) {
        this.value = value
        screens.execute { observers.forEach { it(this.value) } }
    }
}
