package io.github.dizag.trackpad.core.hid

import io.github.dizag.trackpad.core.Scheduler

/** Bluetooth that stands still for a while: what is sent during [stall] arrives when it ends. */
class StallingLink(private val scheduler: Scheduler, private val stall: LongRange) : HidLink {
    class Arrival(val report: HidReport, val atMs: Long)

    val arrivals = mutableListOf<Arrival>()

    override fun send(report: HidReport): Boolean {
        val now = scheduler.nowMs()
        arrivals.add(Arrival(report, if (now in stall) stall.last + 1 else now))
        return true
    }
}
