package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.core.typing.ProbeState

/** The probe text, for the screen's thread. */
interface ProbeControl {
    fun start()

    fun observe(observer: (ProbeState) -> Unit)

    fun stopObserving(observer: (ProbeState) -> Unit)
}
