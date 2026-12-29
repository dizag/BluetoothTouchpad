package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport

/**
 * The far end of the link: what is down there and when it can take the next report. Bluetooth takes
 * one report in about 11 ms, of whatever kind. Given more, the phone loses some without a word, and
 * a key whose release is lost goes on typing.
 */
internal class Computer(
    private val link: HidLink,
    private val scheduler: Scheduler,
    private val intervalMs: Long,
) {
    private var buttons = 0
    private var keyboard = IDLE_KEYBOARD

    /** Later by one interval for each report that left, also for one that did not wait. */
    var readyAtMs = 0L
        private set

    val isKeyboardIdle: Boolean get() = keyboard == IDLE_KEYBOARD

    /** Whether a button is down that is not among [wanted]. */
    fun hasButtonsDownBeyond(wanted: Int): Boolean = buttons and wanted.inv() != 0

    /** Whether a modifier or key is down that is not in [wanted]. */
    fun hasKeysDownBeyond(wanted: HidReport.Keyboard): Boolean =
        keyboard.mods and wanted.mods.inv() != 0 || !wanted.usages.containsAll(keyboard.usages)

    fun send(report: HidReport.Mouse): Boolean {
        val sent = give(report)
        if (sent) buttons = report.buttons
        return sent
    }

    fun send(report: HidReport.Keyboard): Boolean {
        val sent = give(report)
        if (sent) keyboard = report
        return sent
    }

    /** Lets go, right now, of whatever is down. */
    fun releaseHeld() {
        releaseButtons()
        releaseKeys()
    }

    fun releaseButtons() {
        if (buttons != 0) send(HidReport.Mouse(0, 0, 0, 0, 0))
    }

    fun releaseKeys() {
        if (!isKeyboardIdle) send(IDLE_KEYBOARD)
    }

    /** The link is gone, and with it everything that was down. */
    fun forget() {
        buttons = 0
        keyboard = IDLE_KEYBOARD
    }

    private fun give(report: HidReport): Boolean {
        val sent = link.send(report)
        if (sent) readyAtMs = maxOf(readyAtMs, scheduler.nowMs()) + intervalMs
        return sent
    }

    companion object {
        val IDLE_KEYBOARD = HidReport.Keyboard(0, 0)
    }
}
