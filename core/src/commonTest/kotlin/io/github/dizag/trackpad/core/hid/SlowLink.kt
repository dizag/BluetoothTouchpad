package io.github.dizag.trackpad.core.hid

import io.github.dizag.trackpad.core.Scheduler

/**
 * Behaves as Bluetooth on the phone does: one report leaves every [takesMs], the others wait. Once
 * [room] of them wait, new ones are lost until half have left, and [send] still answers true.
 */
class SlowLink(
    private val scheduler: Scheduler,
    private val takesMs: Long = 11,
    private val room: Int = 20,
) : HidLink {
    /** What reached the computer or will. */
    val taken = mutableListOf<HidReport>()
    var lost = 0
        private set
    var mostWaiting = 0
        private set

    private var freeAtMs = 0L
    private var full = false

    override fun send(report: HidReport): Boolean {
        val now = scheduler.nowMs()
        val waiting = ((freeAtMs - now).coerceAtLeast(0) / takesMs).toInt()
        mostWaiting = maxOf(mostWaiting, waiting)
        if (waiting >= room) full = true
        if (waiting <= room / 2) full = false
        if (full) {
            lost++
        } else {
            freeAtMs = maxOf(freeAtMs, now) + takesMs
            taken.add(report)
        }
        return true
    }
}
