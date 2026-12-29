package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.asksKeyboardKind

/** Asks about the kind of keyboard [computer] took the phone for, where that makes a difference. */
fun ViewGroup.addKeyboardKind(computer: ComputerProfile, onChange: (european: Boolean) -> Unit) {
    if (!computer.asksKeyboardKind) return
    addSwitchRow(R.string.european_keyboard, computer.europeanKeyboard, R.string.european_keyboard_note, onChange)
}
