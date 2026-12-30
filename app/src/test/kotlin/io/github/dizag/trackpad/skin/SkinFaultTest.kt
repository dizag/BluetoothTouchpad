package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkinFaultTest {
    private val reports = mutableListOf<String>()
    private var turnedOff = 0
    private val fault = SkinFault(reports::add) { turnedOff++ }

    @Test
    fun onlyTheKindOfTheFirstErrorIsReported() {
        assertFalse(fault.failed)

        fault.hit(IllegalStateException("never written"))
        fault.hit(NoClassDefFoundError())

        assertTrue(fault.failed)
        assertEquals(listOf("IllegalStateException"), reports)
        assertEquals(1, turnedOff)
    }
}
