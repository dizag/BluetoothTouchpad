package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.command.SystemCommand
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.typing.Language
import io.github.dizag.trackpad.core.typing.LanguageSwitch
import io.github.dizag.trackpad.core.typing.LayoutId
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
    /** A Mac has taken the phone for a European keyboard, see [KeyboardKindLink]. */
    val europeanKeyboard: Boolean = false,
)

fun ComputerProfile.wordModInForce(): Int =
    wordMod ?: if (os == HostOs.MAC) Mods.ALT else Mods.CTRL

/** Whether [ComputerProfile.europeanKeyboard] means anything for this computer: only a Mac exchanges keys. */
val ComputerProfile.asksKeyboardKind: Boolean get() = os == HostOs.MAC
