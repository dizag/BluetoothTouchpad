package io.github.dizag.trackpad.core.profile

import kotlin.test.Test
import kotlin.test.assertEquals

class SidewaysSwipeTest {
    @Test
    fun aTelevisionGoesBackWhateverIsChosen() =
        assertEquals(listOf(HostOs.ANDROID_TV), HostOs.entries.filter { it.swipeNavigates(chosen = false) })

    @Test
    fun everySystemGoesBackWhenChosen() =
        assertEquals(HostOs.entries.toList(), HostOs.entries.filter { it.swipeNavigates(chosen = true) })
}
