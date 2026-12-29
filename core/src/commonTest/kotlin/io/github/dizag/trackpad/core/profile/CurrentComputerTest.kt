package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.typing.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CurrentComputerTest {
    private val pc = ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS)
    private val store = FakeProfileStore(pc)
    private val told = mutableListOf<ComputerProfile>()
    private val computer = CurrentComputer(store) { told.add(it) }

    private val toPc = LinkState.Connected(pc.id, "PC")
    private val toOther = LinkState.Connected(HostId("02"), "Other")

    @Test
    fun withNoComputerAMacIsAssumed() {
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun aKnownComputerGivesItsStoredProfile() {
        computer.onState(toPc)
        assertEquals(pc, computer.profile())
        assertTrue(computer.isKnown(pc.id))
    }

    @Test
    fun anUnknownComputerIsTakenForAMac() {
        computer.onState(toOther)
        assertEquals(ComputerProfile(toOther.host, "Other", HostOs.MAC), computer.profile())
        assertFalse(computer.isKnown(toOther.host))
    }

    @Test
    fun theStoreIsReadOncePerConnection() {
        computer.onState(toPc)
        repeat(5) { computer.profile() }
        computer.onState(toPc.copy(name = "Renamed"))
        assertEquals(1, store.loads)
        computer.onState(LinkState.Waiting)
        computer.onState(toPc)
        assertEquals(2, store.loads)
    }

    @Test
    fun aLostLinkDropsTheProfile() {
        computer.onState(toPc)
        computer.onState(LinkState.Waiting)
        assertEquals(HostOs.MAC, computer.profile().os)
        computer.onState(toOther)
        assertEquals(toOther.host, computer.profile().id)
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun anotherComputerWithoutALostLinkDoesNotKeepTheProfile() {
        computer.onState(toPc)
        computer.onState(toOther)
        assertEquals(HostOs.MAC, computer.profile().os)
    }

    @Test
    fun savingTheConnectedComputerTakesEffectAtOnce() {
        computer.onState(toOther)
        val linux = ComputerProfile(toOther.host, "Other", HostOs.LINUX_GNOME)
        computer.save(linux)
        assertEquals(linux, computer.profile())
        assertTrue(computer.isKnown(toOther.host))
        assertEquals(linux, store.profiles[toOther.host])
    }

    @Test
    fun theLanguageOfAStoredComputerIsSaved() {
        computer.onState(toPc)
        computer.saveLanguage(Language.BULGARIAN)
        assertEquals(Language.BULGARIAN, computer.profile().current)
        assertEquals(pc.copy(current = Language.BULGARIAN), store.profiles[pc.id])
    }

    @Test
    fun noProfileIsStoredJustForALanguage() {
        computer.saveLanguage(Language.BULGARIAN)
        computer.onState(toOther)
        computer.saveLanguage(Language.BULGARIAN)
        assertFalse(computer.isKnown(toOther.host))
        assertEquals(setOf(pc.id), store.profiles.keys.toSet())
    }

    @Test
    fun savingAnotherComputerLeavesTheCurrentOne() {
        computer.onState(toPc)
        computer.save(ComputerProfile(toOther.host, "Other", HostOs.LINUX_KDE))
        assertEquals(pc, computer.profile())
        assertEquals(HostOs.LINUX_KDE, store.profiles.getValue(toOther.host).os)
    }

    @Test
    fun theListenerHearsOfAComputerConnectingAndGoing() {
        computer.onState(toPc)
        computer.onState(LinkState.Waiting)
        assertEquals(listOf(HostOs.WINDOWS, HostOs.MAC), told.map { it.os })
    }

    @Test
    fun theListenerHearsOfTheAnswerForTheConnectedComputer() {
        computer.onState(toOther)
        told.clear()
        val linux = ComputerProfile(toOther.host, "Other", HostOs.LINUX_GNOME)
        computer.save(linux)
        assertEquals(listOf(linux), told)
    }

    @Test
    fun theListenerHearsNothingWhileTheProfileInForceStays() {
        computer.onState(toPc)
        told.clear()
        computer.onState(toPc)
        computer.save(pc)
        computer.save(ComputerProfile(toOther.host, "Other", HostOs.LINUX_KDE))
        assertEquals(emptyList<ComputerProfile>(), told)
    }
}
