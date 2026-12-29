package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.output.PointerOut
import io.github.dizag.trackpad.core.output.Releasable

/**
 * Times every report that moves the cursor, from the oldest touch frame whose movement it
 * carries until it is handed to Bluetooth. Frames that move nothing are not timed.
 */
class LatencyLog(
    private val nowMs: () -> Long,
    write: (String) -> Unit,
) : LatencyProbe {
    private val window = LatencyWindow(write)
    private var frameMs = 0L
    private var waitingSinceMs = NOTHING

    /** The movement still waiting, added up: at zero there will be no report for it. */
    private var waitingX = 0
    private var waitingY = 0

    override fun touched(eventTimeMs: Long) {
        frameMs = eventTimeMs
    }

    override fun pointer(out: PointerOut): PointerOut = object : PointerOut by out {
        override fun move(dx: Int, dy: Int) {
            if (waitingSinceMs == NOTHING) waitingSinceMs = frameMs
            waitingX += dx
            waitingY += dy
            if (waitingX == 0 && waitingY == 0) forget()
            out.move(dx, dy)
        }
    }

    override fun link(link: HidLink): HidLink = object : HidLink {
        override fun send(report: HidReport): Boolean {
            val sent = link.send(report)
            if (report is HidReport.Mouse && (report.dx != 0 || report.dy != 0)) {
                if (sent && waitingSinceMs != NOTHING) {
                    val now = nowMs()
                    window.add((now - waitingSinceMs).toInt(), now)
                }
                forget()
            }
            return sent
        }
    }

    override fun releasable(output: Releasable): Releasable = object : Releasable {
        override fun releaseAll() {
            forget()
            output.releaseAll()
        }

        override fun letGo() {
            forget()
            output.letGo()
        }

        override fun linkLost() {
            forget()
            output.linkLost()
        }
    }

    private fun forget() {
        waitingSinceMs = NOTHING
        waitingX = 0
        waitingY = 0
    }

    private companion object {
        const val NOTHING = -1L
    }
}
