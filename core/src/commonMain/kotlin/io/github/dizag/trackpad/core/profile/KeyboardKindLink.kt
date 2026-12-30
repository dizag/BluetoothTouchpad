package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.Keys

/**
 * Sends each key as the computer of [profile] reads it. A Mac that has taken the phone for a
 * European keyboard exchanges two keys: the one left of "1" types "§" there, and its letter comes
 * from [Keys.EUROPEAN]. The phone is not told which kind the Mac chose, so the user can say it.
 */
class KeyboardKindLink(
    private val link: HidLink,
    private val profile: () -> ComputerProfile,
) : HidLink {
    override fun send(report: HidReport): Boolean = link.send(
        if (report is HidReport.Keyboard && exchanges()) {
            report.copy(usages = report.usages.map(::exchanged))
        } else {
            report
        },
    )

    private fun exchanges(): Boolean = profile().let { it.asksKeyboardKind && it.europeanKeyboard }

    private fun exchanged(usage: Int): Int = when (usage) {
        Keys.GRAVE -> Keys.EUROPEAN
        Keys.EUROPEAN -> Keys.GRAVE
        else -> usage
    }
}
