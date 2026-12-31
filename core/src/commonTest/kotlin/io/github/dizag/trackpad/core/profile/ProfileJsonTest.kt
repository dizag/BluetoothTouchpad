package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.LayoutId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileJsonTest {
    private val profile = ComputerProfile(
        id = HostId("AA:BB:CC:DD:EE:FF"),
        name = "Mac \"в хола\"",
        os = HostOs.LINUX_KDE,
        layout = LayoutId.BDS,
        switch = LanguageSwitch.Direct(KeyStroke(Keys.D1, Mods.CTRL), KeyStroke(Keys.D2, Mods.CTRL)),
        usual = Language.BULGARIAN,
        current = Language.OTHER,
        overrides = mapOf(
            SystemCommand.OVERVIEW to KeyStroke(Keys.F3),
            SystemCommand.BACK to KeyStroke(0, Mods.GUI),
        ),
    )

    private val minimal = """{"id":{"address":"00:11"},"name":"PC","os":"WINDOWS"}"""

    private fun assertRoundTrip(p: ComputerProfile) = assertEquals(p, ProfileJson.decode(ProfileJson.encode(p)))

    @Test
    fun roundTrip() {
        assertRoundTrip(profile)
        assertRoundTrip(profile.copy(switch = LanguageSwitch.Manual))
        assertRoundTrip(profile.copy(switch = LanguageSwitch.Toggle(KeyStroke(Keys.SPACE, Mods.GUI))))
        assertRoundTrip(profile.copy(switch = LanguageSwitch.Direct(KeyStroke(Keys.D1), null)))
    }

    @Test
    fun whatIsNotStoredTakesTheDefault() {
        assertEquals(ComputerProfile(HostId("00:11"), "PC", HostOs.WINDOWS), ProfileJson.decode(minimal))
    }

    /** Up to 0.2 it was stored as off without anyone having chosen so. */
    @Test
    fun theKeyboardKindStoredByAnOldVersionDoesNotCount() {
        val old = minimal.dropLast(1) + ""","europeanKeyboard":false}"""
        assertEquals(true, ProfileJson.decode(old)?.europeanKeyboard)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val newer = minimal.dropLast(1) + ""","colour":"red","nested":{"a":[1]}}"""
        assertEquals(ProfileJson.decode(minimal), ProfileJson.decode(newer))
    }

    @Test
    fun brokenJsonGivesNullNotCrash() {
        listOf("", "{", "null", "[]", "42", "not json at all", minimal.dropLast(5)).forEach {
            assertNull(ProfileJson.decode(it), it)
        }
    }

    @Test
    fun anUnknownValueGivesNull() {
        listOf(
            minimal.replace("WINDOWS", "BEOS"),
            minimal.dropLast(1) + ""","layout":"DVORAK"}""",
            minimal.dropLast(1) + ""","switch":{"type":"voice"}}""",
            minimal.dropLast(1) + ""","overrides":{"EJECT":{"usage":4}}}""",
        ).forEach { assertNull(ProfileJson.decode(it), it) }
    }

    @Test
    fun aMissingRequiredFieldGivesNull() {
        listOf(
            """{"name":"PC","os":"WINDOWS"}""",
            """{"id":{"address":"00:11"},"os":"WINDOWS"}""",
            """{"id":{"address":"00:11"},"name":"PC"}""",
        ).forEach { assertNull(ProfileJson.decode(it), it) }
    }

    @Test
    fun theWordModifierIsKept() {
        assertRoundTrip(profile.copy(wordMod = Mods.GUI))
        assertNull(ProfileJson.decode(minimal)!!.wordMod)
    }

    @Test
    fun theKindOfWheelIsKept() {
        assertRoundTrip(profile.copy(finerWheel = false))
        assertEquals(true, ProfileJson.decode(minimal)!!.finerWheel)
    }

    @Test
    fun theScrollSpeedOfATelevisionIsKept() {
        assertRoundTrip(profile.copy(televisionScrollSpeed = 0.5f))
        assertEquals(1f, ProfileJson.decode(minimal)!!.televisionScrollSpeed)
    }

    @Test
    fun theKindOfKeyboardIsKept() {
        assertRoundTrip(profile.copy(europeanKeyboard = false))
        assertEquals(true, ProfileJson.decode(minimal)!!.europeanKeyboard)
    }

    @Test
    fun theWordModifierInForce() {
        val mac = profile.copy(os = HostOs.MAC)
        assertEquals(Mods.ALT, mac.wordModInForce())
        listOf(HostOs.WINDOWS, HostOs.LINUX_GNOME, HostOs.LINUX_KDE).forEach {
            assertEquals(Mods.CTRL, profile.copy(os = it).wordModInForce())
        }
        assertEquals(Mods.GUI, mac.copy(wordMod = Mods.GUI).wordModInForce())
    }
}
