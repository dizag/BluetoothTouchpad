package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.command.SystemCommand
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.typing.Language
import io.github.dizag.trackpad.core.typing.LanguageSwitch
import io.github.dizag.trackpad.core.typing.LayoutId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the app knows about one computer. */
@Serializable
data class ComputerProfile(
    val id: HostId,
    val name: String,
    val os: HostOs,
    val layout: LayoutId = LayoutId.PHONETIC_TRADITIONAL,
    val switch: LanguageSwitch = LanguageSwitch.Manual,
    /** The language the computer is usually left in. */
    val usual: Language = Language.OTHER,
    /** The language it is taken to be in now. */
    val current: Language = usual,
    /** The user's own keys, in place of the system's. */
    val overrides: Map<SystemCommand, KeyStroke> = emptyMap(),
    /** The modifier that moves by words; null for the system's own. */
    val wordMod: Int? = null,
    /**
     * Whether a Mac takes the phone for a European keyboard, as it usually does, see [KeyboardKindLink].
     * Stored under a new name: up to 0.2 the old one was written as off without the user choosing so.
     */
    @SerialName("macSeesEuropeanKeyboard")
    val europeanKeyboard: Boolean = true,
)

fun ComputerProfile.wordModInForce(): Int =
    wordMod ?: if (os == HostOs.MAC) Mods.ALT else Mods.CTRL

/** Whether [ComputerProfile.europeanKeyboard] means anything for this computer: only a Mac exchanges keys. */
val ComputerProfile.asksKeyboardKind: Boolean get() = os == HostOs.MAC
