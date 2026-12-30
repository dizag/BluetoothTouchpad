package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.asksWheelKind

/** Asks whether [computer] has read the wheel's resolution, where that makes a difference. */
fun ViewGroup.addWheelKind(computer: ComputerProfile, onChange: (finer: Boolean) -> Unit) {
    if (!computer.asksWheelKind) return
    addSwitchRow(R.string.finer_wheel, computer.finerWheel, R.string.finer_wheel_note, onChange)
}
