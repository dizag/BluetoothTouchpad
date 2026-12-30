package io.github.dizag.magnifier.core.text

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CyrillicTest {
    @Test
    fun halfOfTheLettersIsEnough() {
        assertTrue("аб cd".isHalfCyrillic())
        assertFalse("аб cde".isHalfCyrillic())
    }

    @Test
    fun onlyLettersCount() {
        assertTrue("а 500 g!".isHalfCyrillic())
        assertTrue("500 + 20".isHalfCyrillic())
    }
}
