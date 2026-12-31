package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.motion.HostWheel
import io.github.dizag.trackpad.core.motion.ScrollSettings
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
    /**
     * Whether a Mac has read the wheel's resolution. The phone cannot ask it, so it is taken to have.
     * One paired before the app declared a resolution has not, until it is paired again.
     */
    val finerWheel: Boolean = true,
    /** Multiplies the scrolling on a television, see [scrollSpeed]. */
    val televisionScrollSpeed: Float = ScrollSettings().speed,
)

val ComputerProfile.hostWheel: HostWheel
    get() = when {
        os != HostOs.MAC -> HostWheel.EVEN
        finerWheel -> HostWheel.FINER_MAC
        else -> HostWheel.MAC
    }

fun ComputerProfile.wordModInForce(): Int = wordMod ?: os.wordMod

/** The modifier that moves by words on this system. */
val HostOs.wordMod: Int get() = if (this == HostOs.MAC) Mods.ALT else Mods.CTRL

/** Whether dictation ends with a full stop: on a television it mostly fills in a search. */
val HostOs.takesFullStop: Boolean get() = this != HostOs.ANDROID_TV

/** Whether [ComputerProfile.europeanKeyboard] means anything for this computer: only a Mac exchanges keys. */
val ComputerProfile.asksKeyboardKind: Boolean get() = os == HostOs.MAC

/** Whether [ComputerProfile.finerWheel] means anything for this computer: only a Mac speeds the wheel up. */
val ComputerProfile.asksWheelKind: Boolean get() = os == HostOs.MAC

/** Whether three fingers sideways go back and forward: as [chosen], but a television has no desktops to change. */
fun HostOs.swipeNavigates(chosen: Boolean): Boolean = chosen || this == HostOs.ANDROID_TV

/** Whether [ComputerProfile.televisionScrollSpeed] is the speed in force: each wheel step is a big jump on a television. */
val ComputerProfile.hasOwnScrollSpeed: Boolean get() = os == HostOs.ANDROID_TV

/** The scrolling speed in force, where [ofComputers] is the one chosen for all computers. */
fun ComputerProfile.scrollSpeed(ofComputers: Float): Float =
    if (hasOwnScrollSpeed) televisionScrollSpeed else ofComputers
