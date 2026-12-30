package io.github.dizag.trackpad.ports

import io.github.dizag.shared.Observed

/** An [Observed] that is read from somewhere, so what is shown may be old. */
interface Refreshed<out T> : Observed<T> {
    fun refresh()
}
