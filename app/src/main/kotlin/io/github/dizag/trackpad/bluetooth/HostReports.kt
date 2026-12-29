package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.EncodedReport
import io.github.dizag.trackpad.core.hid.HidDescriptor
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.LinkListener

enum class ReportType { INPUT, OUTPUT, FEATURE }

/** What the computer writes to and reads from the reports of [HidDescriptor]. */
class HostReports(private val listener: LinkListener) {
    private val mouse = HidReport.Mouse(0, 0, 0, 0, 0).encode().data
    private var keyboard = HidReport.Keyboard(0, 0).encode().data
    private var multiplier: Byte = 0
    private var leds: Byte = 0

    /** A report written by the computer; false if there is no such report to write. */
    fun set(type: ReportType, id: Int, data: ByteArray): Boolean {
        val value = data.firstOrNull() ?: return false
        when {
            type == ReportType.FEATURE && id == HidDescriptor.MOUSE_ID -> {
                multiplier = value
                listener.onFineScroll(value.toInt() != 0)
            }
            type == ReportType.OUTPUT && id == HidDescriptor.KEYBOARD_ID -> {
                leds = value
                listener.onCapsLock(capsLock())
            }
            else -> return false
        }
        return true
    }

    /** The current value of a report, or null if there is no such report. */
    fun get(type: ReportType, id: Int): ByteArray? = when (type) {
        ReportType.INPUT -> when (id) {
            HidDescriptor.MOUSE_ID -> mouse.copyOf()
            HidDescriptor.KEYBOARD_ID -> keyboard.copyOf()
            else -> null
        }
        ReportType.OUTPUT -> if (id == HidDescriptor.KEYBOARD_ID) byteArrayOf(leds) else null
        ReportType.FEATURE -> if (id == HidDescriptor.MOUSE_ID) byteArrayOf(multiplier) else null
    }

    /** Remembers an input report that reached the computer. */
    fun sent(report: EncodedReport) {
        when (report.id) {
            // Movement is relative and already delivered; only the buttons stay.
            HidDescriptor.MOUSE_ID -> mouse[0] = report.data[0]
            HidDescriptor.KEYBOARD_ID -> keyboard = report.data.copyOf()
        }
    }

    /** The computer is gone, and with it everything it had switched on. */
    fun reset() {
        if (multiplier.toInt() != 0) listener.onFineScroll(false)
        if (capsLock()) listener.onCapsLock(false)
        multiplier = 0
        leds = 0
        mouse.fill(0)
        keyboard.fill(0)
    }

    private fun capsLock() = leds.toInt() and CAPS_LOCK_LED != 0

    private companion object {
        const val CAPS_LOCK_LED = 0x02
    }
}
