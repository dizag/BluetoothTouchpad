package io.github.dizag.trackpad.core.hid

import kotlinx.serialization.Serializable

/** One key press: a usage from [Keys] with [Mods]; usage 0 means only the modifiers. */
@Serializable
data class KeyStroke(val usage: Int, val mods: Int = 0)

/** Modifier bits of the keyboard report (left-hand keys). */
object Mods {
    const val CTRL = 1
    const val SHIFT = 2
    const val ALT = 4
    const val GUI = 8
}

/** Usages from HID Usage Page 0x07 (Keyboard/Keypad). Names follow the US layout. */
object Keys {
    const val A = 0x04
    const val B = 0x05
    const val C = 0x06
    const val D = 0x07
    const val E = 0x08
    const val F = 0x09
    const val G = 0x0A
    const val H = 0x0B
    const val I = 0x0C
    const val J = 0x0D
    const val K = 0x0E
    const val L = 0x0F
    const val M = 0x10
    const val N = 0x11
    const val O = 0x12
    const val P = 0x13
    const val Q = 0x14
    const val R = 0x15
    const val S = 0x16
    const val T = 0x17
    const val U = 0x18
    const val V = 0x19
    const val W = 0x1A
    const val X = 0x1B
    const val Y = 0x1C
    const val Z = 0x1D

    const val D1 = 0x1E
    const val D2 = 0x1F
    const val D3 = 0x20
    const val D4 = 0x21
    const val D5 = 0x22
    const val D6 = 0x23
    const val D7 = 0x24
    const val D8 = 0x25
    const val D9 = 0x26
    const val D0 = 0x27

    const val ENTER = 0x28
    const val ESCAPE = 0x29
    const val BACKSPACE = 0x2A
    const val TAB = 0x2B
    const val SPACE = 0x2C

    const val MINUS = 0x2D
    const val EQUAL = 0x2E
    const val LEFT_BRACKET = 0x2F
    const val RIGHT_BRACKET = 0x30
    const val BACKSLASH = 0x31
    const val SEMICOLON = 0x33
    const val APOSTROPHE = 0x34
    const val GRAVE = 0x35
    const val COMMA = 0x36
    const val PERIOD = 0x37
    const val SLASH = 0x38
    const val CAPS_LOCK = 0x39

    const val F1 = 0x3A
    const val F2 = 0x3B
    const val F3 = 0x3C
    const val F4 = 0x3D
    const val F5 = 0x3E
    const val F6 = 0x3F
    const val F7 = 0x40
    const val F8 = 0x41
    const val F9 = 0x42
    const val F10 = 0x43
    const val F11 = 0x44
    const val F12 = 0x45

    const val PAGE_UP = 0x4B
    const val DELETE = 0x4C
    const val PAGE_DOWN = 0x4E
    const val RIGHT_ARROW = 0x4F
    const val LEFT_ARROW = 0x50
    const val DOWN_ARROW = 0x51
    const val UP_ARROW = 0x52

    const val KEYPAD_DIVIDE = 0x54
    const val KEYPAD_MULTIPLY = 0x55
    const val KEYPAD_MINUS = 0x56
    const val KEYPAD_PLUS = 0x57

    /** The key European keyboards have between the left Shift and Z; US ones do not have it. */
    const val EUROPEAN = 0x64
}
