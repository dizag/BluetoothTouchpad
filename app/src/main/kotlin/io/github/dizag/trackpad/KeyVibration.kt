package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics

/** A tick for each press of a panel key that was taken, while [enabled] says so. */
class KeyVibration(
    private val haptics: Haptics,
    private val enabled: () -> Boolean,
) {
    fun pressed() {
        if (enabled()) haptics.play(Buzz.KEY)
    }
}
