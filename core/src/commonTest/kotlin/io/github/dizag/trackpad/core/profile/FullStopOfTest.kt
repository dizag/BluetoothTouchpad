package io.github.dizag.trackpad.core.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class FullStopOfTest {
    @Test
    fun onlyATelevisionTakesNoFullStop() =
        assertEquals(listOf(HostOs.ANDROID_TV), HostOs.entries.filterNot { it.takesFullStop })
}
