package io.github.dizag.trackpad.core.output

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

            override fun key(usage: Int, down: Boolean, withMods: Int): Boolean {
                passed.add("key $usage $down $withMods")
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
        assertTrue(keys.key(4, true, 2))
        assertTrue(keys.mod(1, true))
        taken = false
        assertFalse(keys.key(5, true))
        assertFalse(keys.mod(2, true))
        assertEquals(listOf("key 4 true 2", "mod 1 true", "key 5 true 0", "mod 2 true"), passed)
    }

    @Test
    fun withNoComputerPressesAreRefusedAndReleasesPass() {
        connected = false
        assertFalse(keys.key(4, true))
        assertFalse(keys.mod(1, true))
        assertEquals(emptyList(), passed)
        assertTrue(keys.key(4, false))
        assertTrue(keys.mod(1, false))
        assertEquals(listOf("key 4 false 0", "mod 1 false"), passed)
        connected = true
        assertTrue(keys.key(4, true))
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
