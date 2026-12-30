package io.github.dizag.trackpad.ui

import android.content.Intent
import io.github.dizag.shared.Observed
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.output.ButtonOut
import io.github.dizag.trackpad.ports.TouchInput

/** What the screen needs from the application. */
interface ScreenHost : PairingHost {
    val status: Observed<LinkState?>

    /** Where the touches on the trackpad go. */
    val touch: TouchInput

    /** Where the presses of the visible buttons go. */
    val buttons: ButtonOut

    /** Opens LoudLens. The screen knows only that it can be opened. */
    val loudLens: Intent
}
