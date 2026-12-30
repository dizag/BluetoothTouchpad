package io.github.dizag.trackpad.ui.panel

/** Fingers on the keys [K] and the modifiers [M] of a panel, as the screen says it. */
interface KeyActions<K, M> {
    fun keyDown(k: K)

    fun keyUp(k: K)

    fun modDown(m: M)

    fun modUp(m: M)
}
