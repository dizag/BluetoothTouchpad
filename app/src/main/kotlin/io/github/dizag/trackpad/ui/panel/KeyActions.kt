package io.github.dizag.trackpad.ui.panel

/** Fingers on the keys [K] of a panel, as the screen says it. */
interface KeyActions<K> {
    fun keyDown(k: K)

    fun keyUp(k: K)
}
