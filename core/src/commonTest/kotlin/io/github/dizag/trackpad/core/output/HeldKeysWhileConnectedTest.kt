package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.KeyStroke
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeldKeysWhileConnectedTest {
    private val passed = mutableListOf<String>()
    private var taken = true
    private var connected = true
    private val keys = HeldKeysWhileConnected(
        object : HeldKeys {
            override fun takesPresses() = taken

            override fun tap(stroke: KeyStroke): Boolean {
                passed.add("tap ${stroke.usage} ${stroke.mods}")
                return taken
            }

            override fun mod(mod: Int, down: Boolean): Boolean {
                passed.add("mod $mod $down")
                return taken
            }
        },
    ) { connected }

    @Test
    fun connectedEverythingPassesWithItsAnswer() {
        assertTrue(keys.tap(KeyStroke(4, 2)))
        assertTrue(keys.mod(1, true))
        taken = false
        assertFalse(keys.tap(KeyStroke(5)))
        assertFalse(keys.mod(2, true))
        assertEquals(listOf("tap 4 2", "mod 1 true", "tap 5 0", "mod 2 true"), passed)
    }

    @Test
    fun withNoComputerPressesAreRefusedAndReleasesPass() {
        connected = false
        assertFalse(keys.tap(KeyStroke(4)))
        assertFalse(keys.mod(1, true))
        assertEquals(emptyList(), passed)
        assertTrue(keys.mod(1, false))
        assertEquals(listOf("mod 1 false"), passed)
        connected = true
        assertTrue(keys.tap(KeyStroke(4)))
    }

    @Test
    fun pressesAreTakenWhenThereIsAComputerAndItsKeysTakeThem() {
        assertTrue(keys.takesPresses())
        taken = false
        assertFalse(keys.takesPresses())
        taken = true
        connected = false
        assertFalse(keys.takesPresses())
    }
}
