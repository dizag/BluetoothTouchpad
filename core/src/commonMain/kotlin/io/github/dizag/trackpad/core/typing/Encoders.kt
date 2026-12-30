package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.layout.LatinLayout
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.layout.MacAccents
import io.github.dizag.trackpad.core.layout.NoAccents
import io.github.dizag.trackpad.core.layout.TextEncoder
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language

private val macLatin = LatinLayout(MacAccents)
private val plainLatin = LatinLayout(NoAccents)

/** How this computer types a text once it is in [language]. */
internal fun ComputerProfile.encoderFor(language: Language): TextEncoder = when (language) {
    Language.BULGARIAN -> Layouts.get(layout)
    Language.OTHER -> if (os == HostOs.MAC) macLatin else plainLatin
}
