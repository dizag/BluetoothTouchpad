package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.output.PointerOut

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

    override fun touched(eventTimeMs: Long) {
        frameMs = eventTimeMs
    }

    override fun pointer(out: PointerOut): PointerOut = object : PointerOut by out {
        override fun move(dx: Int, dy: Int) {
            // Movement that was dropped instead of sent must not age the next one.
            if (waitingSinceMs == NOTHING || frameMs - waitingSinceMs > LatencyWindow.PAUSE_MS) {
                waitingSinceMs = frameMs
            }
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
                waitingSinceMs = NOTHING
            }
            return sent
        }
    }

    private companion object {
        const val NOTHING = -1L
    }
}
