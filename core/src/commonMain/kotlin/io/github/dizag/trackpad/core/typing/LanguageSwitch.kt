package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How a computer changes its input language. The serial names are what is stored. */
@Serializable
sealed interface LanguageSwitch {
    /** The user switches by hand. */
    @Serializable
    @SerialName("manual")
    data object Manual : LanguageSwitch

    /** One combination goes to the next language. */
    @Serializable
    @SerialName("toggle")
    data class Toggle(val stroke: KeyStroke) : LanguageSwitch

    /** A combination of its own to Bulgarian and, maybe, one back. */
    @Serializable
    @SerialName("direct")
    data class Direct(val toBulgarian: KeyStroke, val back: KeyStroke?) : LanguageSwitch
}
