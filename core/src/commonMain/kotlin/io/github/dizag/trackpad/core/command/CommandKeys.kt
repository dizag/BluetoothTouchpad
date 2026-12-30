package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.SystemCommand

/** Types the keys of a command. */
class CommandKeys(
    private val keys: KeyOut,
    private val stroke: (SystemCommand) -> KeyStroke,
) {
    fun send(command: SystemCommand, times: Int = 1) {
        if (times > 0) keys.submit(List(times) { KeyStep.Tap(stroke(command)) })
    }
}
