package io.github.dizag.trackpad.ui.settings

import io.github.dizag.shared.Observed
import io.github.dizag.trackpad.core.typing.ProbeState

/** The probe text, for the screen's thread. */
interface ProbeControl : Observed<ProbeState> {
    fun start()
}
