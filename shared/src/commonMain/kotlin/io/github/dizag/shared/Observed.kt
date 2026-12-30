package io.github.dizag.shared

/** Something a screen follows while it is seen. Used on the screens' thread. */
interface Observed<out T> {
    /** [observer] hears the last value at once and then every change. */
    fun observe(observer: (T) -> Unit)

    fun stopObserving(observer: (T) -> Unit)
}
