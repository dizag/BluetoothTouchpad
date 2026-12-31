package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollSpeedOfTest {
    private fun computer(os: HostOs) = ComputerProfile(HostId("01"), "PC", os)

    @Test
    fun aTelevisionDoesNotTakeTheSpeedOfTheComputers() =
        assertEquals(1f, computer(HostOs.ANDROID_TV).scrollSpeed(ofComputers = 2.7f))

    @Test
    fun aTelevisionScrollsAtItsOwnSpeed() =
        assertEquals(0.5f, computer(HostOs.ANDROID_TV).copy(televisionScrollSpeed = 0.5f).scrollSpeed(ofComputers = 2.7f))

    @Test
    fun theSpeedOfATelevisionChangesNoComputer() {
        for (os in HostOs.entries - HostOs.ANDROID_TV) {
            assertEquals(2.7f, computer(os).copy(televisionScrollSpeed = 0.5f).scrollSpeed(ofComputers = 2.7f), os.name)
        }
    }
}
