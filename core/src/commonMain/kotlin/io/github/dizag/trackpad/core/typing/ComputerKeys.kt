package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.Language

/** Which characters a computer can be given. */
fun interface ComputerKeys {
    /** Whether there is a key for [char], or another way to type it, while the computer is in [language]. */
    fun has(char: Char, language: Language): Boolean
}

/** The keys of the computer that [profile] tells of at the time of each question. */
class KeysOfProfile(private val profile: () -> ComputerProfile) : ComputerKeys {
    override fun has(char: Char, language: Language): Boolean =
        profile().encoderFor(language).encode(char.toString(), capsLock = false).skipped.isEmpty()
}
