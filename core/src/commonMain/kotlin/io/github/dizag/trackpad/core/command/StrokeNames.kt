package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs

/** What is written on a key. A sign is [spoken] with a word. */
data class KeyCap(val label: String, val spoken: String? = null)

/** The keys and combinations as they are written on the keys of a computer. */
object StrokeNames {
    private val modifiers = listOf(Mods.CTRL, Mods.ALT, Mods.SHIFT, Mods.GUI)

    private val named: Map<Int, String> = buildMap {
        ('A'..'Z').forEachIndexed { i, letter -> put(Keys.A + i, letter.toString()) }
        "1234567890".forEachIndexed { i, digit -> put(Keys.D1 + i, digit.toString()) }
        put(Keys.SPACE, "Space")
        put(Keys.TAB, "Tab")
        put(Keys.CAPS_LOCK, "Caps Lock")
        put(Keys.ENTER, "Enter")
        put(Keys.ESCAPE, "Esc")
        put(Keys.BACKSPACE, "Backspace")
        (1..12).forEach { put(Keys.F1 + it - 1, "F$it") }
        put(Keys.LEFT_ARROW, "←")
        put(Keys.RIGHT_ARROW, "→")
        put(Keys.UP_ARROW, "↑")
        put(Keys.DOWN_ARROW, "↓")
        put(Keys.PAGE_UP, "Page Up")
        put(Keys.PAGE_DOWN, "Page Down")
        put(Keys.MINUS, "-")
        put(Keys.EQUAL, "=")
        put(Keys.LEFT_BRACKET, "[")
        put(Keys.RIGHT_BRACKET, "]")
        put(Keys.BACKSLASH, "\\")
        put(Keys.SEMICOLON, ";")
        put(Keys.APOSTROPHE, "'")
        put(Keys.GRAVE, "`")
        put(Keys.COMMA, ",")
        put(Keys.PERIOD, ".")
        put(Keys.SLASH, "/")
    }

    /** The keys a combination can have, in the order they are offered. */
    val keys: List<Int> = named.keys.toList()

    fun modifier(mod: Int, os: HostOs): String = when (mod) {
        Mods.CTRL -> "Ctrl"
        Mods.SHIFT -> "Shift"
        Mods.ALT -> if (os == HostOs.MAC) "Option" else "Alt"
        else -> when (os) {
            HostOs.MAC -> "Cmd"
            HostOs.WINDOWS -> "Win"
            HostOs.LINUX_GNOME, HostOs.LINUX_KDE, HostOs.ANDROID_TV -> "Super"
        }
    }

    /** A modifier as it is written on its key. */
    fun cap(mod: Int, os: HostOs): KeyCap = when {
        os == HostOs.MAC && mod == Mods.ALT -> KeyCap("⌥", "Option")
        os == HostOs.MAC && mod == Mods.GUI -> KeyCap("⌘", "Command")
        else -> KeyCap(modifier(mod, os))
    }

    /** A key without a name here, which only a newer version could have stored, gets its number. */
    fun key(usage: Int): String = named[usage] ?: "#$usage"

    fun name(stroke: KeyStroke, os: HostOs): String {
        val parts = modifiers.filter { stroke.mods and it != 0 }.map { modifier(it, os) }
        return (if (stroke.usage == 0) parts else parts + key(stroke.usage)).joinToString("+")
    }
}

/** A combination of the modifiers [mods] and the key [usage], 0 for none; null if it is empty. */
fun combination(mods: Int, usage: Int): KeyStroke? =
    if (mods == 0 && usage == 0) null else KeyStroke(usage, mods)
