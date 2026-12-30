package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.MouseButton

/** The mouse buttons. */
interface ButtonOut {
    fun button(b: MouseButton, down: Boolean)
}

/** Pointer movement, scrolling and buttons. */
interface PointerOut : ButtonOut {
    fun move(dx: Int, dy: Int)

    fun wheel(v: Int, h: Int)
}

sealed interface KeyStep {
    /** Press and release. */
    data class Tap(val stroke: KeyStroke) : KeyStep

    data class Pause(val ms: Long) : KeyStep
}

/** Typing. */
interface KeyOut {
    /**
     * Types [batch] as a whole; [onDone] is called exactly once. [onSent] hears after each step how
     * many have reached the computer, and must not submit anything.
     */
    fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit = {},
        onDone: (completed: Boolean) -> Unit = {},
    )
}

/**
 * Single keys under modifiers that stay down until released. A key itself never stays down: on a
 * slow link its release comes late, and meanwhile the computer would repeat it.
 */
interface HeldKeys {
    /** Whether a press would be taken now, for what shows it before anything is sent. */
    fun takesPresses(): Boolean

    /** Presses [stroke] and lets go of it, but not of what [mod] holds. Returns false if it was not taken. */
    fun tap(stroke: KeyStroke): Boolean

    /** Returns false if nothing changed: a press was not taken. */
    fun mod(mod: Int, down: Boolean): Boolean
}

/** Letting go of everything at once. */
interface Releasable {
    /** Drops everything waiting and lets go of everything down, without waiting for the scheduler. */
    fun releaseAll()

    /**
     * Lets go of buttons and held modifiers and drops what waits for them, but typing runs to its end.
     */
    fun letGo()

    /** Like [releaseAll], but there is nobody left to send to. */
    fun linkLost()
}
