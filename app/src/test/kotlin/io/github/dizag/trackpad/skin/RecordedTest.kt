package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class RecordedTest {
    @Test
    fun itCountsFromWhenItWasMade() {
        var now = 7_000_000_000
        val recorded = Recorded { now }
        assertEquals(0f, recorded.seconds)

        now += 1_500_000_000

        assertEquals(1.5f, recorded.seconds)
    }
}
