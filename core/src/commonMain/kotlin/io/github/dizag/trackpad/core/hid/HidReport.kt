package io.github.dizag.trackpad.core.hid

enum class MouseButton(val bit: Int) { LEFT(1), RIGHT(2), MIDDLE(4) }

/** A report ready to send: the report id and the payload without it. */
class EncodedReport(val id: Int, val data: ByteArray)

/** An input report laid out as [HidDescriptor] declares it. */
sealed interface HidReport {
    fun encode(): EncodedReport

    /** Relative movement; values outside the report's range are clamped. */
    data class Mouse(val buttons: Int, val dx: Int, val dy: Int, val wheel: Int, val pan: Int) : HidReport {
        override fun encode(): EncodedReport {
            val x = dx.coerceIn(-MAX_MOVE, MAX_MOVE)
            val y = dy.coerceIn(-MAX_MOVE, MAX_MOVE)
            val data = byteArrayOf(
                buttons.toByte(),
                x.toByte(), (x shr 8).toByte(),
                y.toByte(), (y shr 8).toByte(),
                wheel.coerceIn(-MAX_SCROLL, MAX_SCROLL).toByte(),
                pan.coerceIn(-MAX_SCROLL, MAX_SCROLL).toByte(),
            )
            return EncodedReport(HidDescriptor.MOUSE_ID, data)
        }

        internal companion object {
            const val MAX_MOVE = 32767
            const val MAX_SCROLL = 127
        }
    }

    /** The complete keyboard state: modifier bits and the keys held down. */
    data class Keyboard(val mods: Int, val usages: List<Int>) : HidReport {
        /** A single key; usage 0 means no key, only modifiers. */
        constructor(mods: Int, usage: Int) : this(mods, if (usage == 0) emptyList() else listOf(usage))

        init {
            require(usages.size <= MAX_KEYS) { "at most $MAX_KEYS keys, got ${usages.size}" }
        }

        override fun encode(): EncodedReport {
            val data = ByteArray(FIRST_KEY + MAX_KEYS)
            data[0] = mods.toByte()
            usages.forEachIndexed { i, usage -> data[FIRST_KEY + i] = usage.toByte() }
            return EncodedReport(HidDescriptor.KEYBOARD_ID, data)
        }

        internal companion object {
            const val MAX_KEYS = 6
            const val FIRST_KEY = 2 // after the modifiers and the reserved byte
        }
    }
}
