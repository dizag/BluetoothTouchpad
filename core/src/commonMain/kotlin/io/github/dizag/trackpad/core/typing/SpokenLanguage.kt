package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.profile.Language

/** What the owner speaks while holding a talk button; [writtenIn] is what the computer must be in. */
enum class SpokenLanguage(val writtenIn: Language) {
    BULGARIAN(Language.BULGARIAN),
    ENGLISH(Language.OTHER),
    FRENCH(Language.OTHER),
}
