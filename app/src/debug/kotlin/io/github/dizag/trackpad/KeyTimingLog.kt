package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport

/**
 * Times the key reports as they are handed to Bluetooth, to tell a delay in the app from one on the
 * link. Writes times and counts only, never which keys. A key held by a finger, or one that was down
 * when the link was lost, also shows as a long time. Core thread only.
 */
class KeyTimingLog(
    private val link: HidLink,
    private val scheduler: Scheduler,
    private val write: (String) -> Unit,
) : HidLink {
    private var reports = 0
    private var longestDownMs = 0L
    private var longestGapMs = 0L
    private var slowestSendMs = 0L
    private var lastMs = 0L
    private var downSinceMs: Long? = null
    private var summary: Cancellable? = null

    override fun send(report: HidReport): Boolean {
        if (report !is HidReport.Keyboard) return link.send(report)
        val before = scheduler.nowMs()
        val sent = link.send(report)
        val after = scheduler.nowMs()
        if (reports > 0) longestGapMs = maxOf(longestGapMs, before - lastMs)
        reports++
        lastMs = after
        slowestSendMs = maxOf(slowestSendMs, after - before)
        if (sent) follow(report, before, after)
        summary?.cancel()
        summary = scheduler.at(after + QUIET_MS, ::summarize)
        return sent
    }

    private fun follow(report: HidReport.Keyboard, before: Long, after: Long) {
        val since = downSinceMs
        if (report.mods != 0 || report.usages.isNotEmpty()) {
            if (since == null) downSinceMs = before
            return
        }
        if (since == null) return
        downSinceMs = null
        val downMs = after - since
        longestDownMs = maxOf(longestDownMs, downMs)
        if (downMs >= LATE_MS) write("a key was down for $downMs ms, report $reports")
    }

    private fun summarize() {
        write(
            "$reports key reports: longest down $longestDownMs ms, longest gap $longestGapMs ms, " +
                "slowest send $slowestSendMs ms",
        )
        reports = 0
        longestDownMs = 0
        longestGapMs = 0
        slowestSendMs = 0
    }

    private companion object {
        /** Silence after which the typing is over. */
        const val QUIET_MS = 1000L

        /** Well above the pace of the link, well below the start of key repeat. */
        const val LATE_MS = 60L
    }
}
