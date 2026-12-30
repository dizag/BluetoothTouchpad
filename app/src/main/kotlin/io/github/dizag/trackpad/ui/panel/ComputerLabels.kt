package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.wordMod
import io.github.dizag.trackpad.core.profile.wordModInForce
import io.github.dizag.trackpad.ui.ScreenValue
import java.util.concurrent.Executor

/**
 * What the labels of the panels say about the computer. While none is connected they stay as they
 * were for the last one, which is most likely the next one too.
 */
class ComputerLabels(screens: Executor, private val connected: () -> Boolean) {
    /** The modifier the word button sends. */
    val wordModifier = ScreenValue(screens, StrokeNames.cap(HostOs.ASSUMED.wordMod, HostOs.ASSUMED))

    val hostOs = ScreenValue(screens, HostOs.ASSUMED)

    /** The profile in force is [now]; with no computer it is only an assumed one. */
    fun profileChanged(now: ComputerProfile) {
        if (!connected()) return
        wordModifier.set(StrokeNames.cap(now.wordModInForce(), now.os))
        hostOs.set(now.os)
    }
}
