package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.HeldKeys

/**
 * The keys of a panel under a finger. Each is sent when it is touched; the latest repeats while it
 * stays so, if it is a key that repeats.
 */
internal class TouchedKeys<K>(private val held: HeldKeys, scheduler: Scheduler) : PanelInput, PanelHold {
    private val touched = mutableSetOf<K>()
    private val repeat = KeyRepeat(held, scheduler)
    private var latest: K? = null

    /** Whether a press of [k] would be taken now. */
    fun takes(k: K): Boolean = k !in touched && held.takesPresses()

    /** Returns whether the press was taken. */
    fun press(k: K, stroke: KeyStroke): Boolean {
        if (k in touched || !held.tap(stroke)) return false
        touched.add(k)
        latest = k
        repeat.start(stroke)
        return true
    }

    fun release(k: K) {
        touched.remove(k)
        if (k == latest) stopRepeating()
    }

    override fun clear() {
        touched.clear()
        stopRepeating()
    }

    /** Nothing of a key is down on the computer. */
    override fun letGo() = clear()

    private fun stopRepeating() {
        latest = null
        repeat.stop()
    }
}
