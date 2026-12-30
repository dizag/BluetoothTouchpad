package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.Cancellable

/** Says that something may have changed, but not what. Used on the thread of the screens. */
interface Signal {
    fun watch(onSignal: () -> Unit): Cancellable
}
